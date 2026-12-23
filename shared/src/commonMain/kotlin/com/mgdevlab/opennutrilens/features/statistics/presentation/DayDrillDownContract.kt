package com.mgdevlab.opennutrilens.features.statistics.presentation

import com.mgdevlab.opennutrilens.features.statistics.domain.DayDrillDownSnapshot
import kotlinx.datetime.LocalDate

/**
 * Immutable MVI state for the read-only Statistics Day Drill-Down screen.
 */
data class DayDrillDownState(
    val date: LocalDate,
    val snapshot: DayDrillDownSnapshot? = null,
    val isLoading: Boolean = true,
)

/**
 * User intents handled by [DayDrillDownViewModel].
 */
sealed interface DayDrillDownIntent {
    data object OpenOnTodayTab : DayDrillDownIntent
}

/**
 * One-shot effects emitted by [DayDrillDownViewModel].
 */
sealed interface DayDrillDownEffect {
    data class NavigateToTodayTab(val date: LocalDate) : DayDrillDownEffect
}
