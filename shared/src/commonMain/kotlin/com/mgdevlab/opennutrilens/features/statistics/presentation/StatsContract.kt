package com.mgdevlab.opennutrilens.features.statistics.presentation

import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveStatisticsRangeUseCase
import com.mgdevlab.opennutrilens.features.statistics.domain.StatisticsRangeSummary
import com.mgdevlab.opennutrilens.features.statistics.domain.StatsTimeRange
import kotlinx.datetime.LocalDate

/**
 * Immutable MVI state for the Statistics & History tab.
 */
data class StatsState(
    val today: LocalDate,
    val minDate: LocalDate = today,
    val timeRange: StatsTimeRange = StatsTimeRange.WEEK,
    val anchorDate: LocalDate = today,
    val summary: StatisticsRangeSummary? = null,
    val isLoading: Boolean = true,
    val showDatePicker: Boolean = false,
) {
    private val bounds: Pair<LocalDate, LocalDate>
        get() = ObserveStatisticsRangeUseCase.rangeBoundsFor(timeRange, anchorDate)

    val startDate: LocalDate get() = bounds.first
    val endDate: LocalDate get() = bounds.second

    val canStepPrevious: Boolean get() = startDate > minDate
    val canStepNext: Boolean get() = endDate < today
    val isCurrentWindow: Boolean get() = today in startDate..endDate
}

/**
 * User intents handled by [StatsViewModel].
 */
sealed interface StatsIntent {
    data class SelectTimeRange(val timeRange: StatsTimeRange) : StatsIntent
    data object PreviousPeriod : StatsIntent
    data object NextPeriod : StatsIntent
    data object JumpToCurrentPeriod : StatsIntent
    data object OpenDatePicker : StatsIntent
    data object DismissDatePicker : StatsIntent
    data class PickDateForDrillDown(val date: LocalDate) : StatsIntent
    data class SelectDayBar(val date: LocalDate) : StatsIntent
}

/**
 * One-shot navigation effects emitted by [StatsViewModel].
 */
sealed interface StatsEffect {
    data class NavigateToDayDrillDown(val date: LocalDate) : StatsEffect
}
