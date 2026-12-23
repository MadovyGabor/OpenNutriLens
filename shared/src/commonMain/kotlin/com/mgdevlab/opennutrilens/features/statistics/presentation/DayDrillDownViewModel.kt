package com.mgdevlab.opennutrilens.features.statistics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveDayDrillDownUseCase
import kotlin.time.Clock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Unidirectional MVI ViewModel for the Statistics Day Drill-Down screen.
 */
class DayDrillDownViewModel(
    dateIso: String,
    private val observeDayDrillDownUseCase: ObserveDayDrillDownUseCase,
    clock: Clock = Clock.System,
    timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val targetDate: LocalDate = runCatching { LocalDate.parse(dateIso) }
        .getOrElse { clock.todayIn(timeZoneProvider()) }

    private val _state = MutableStateFlow(DayDrillDownState(date = targetDate))
    val state: StateFlow<DayDrillDownState> = _state.asStateFlow()

    private val _effects = Channel<DayDrillDownEffect>(Channel.BUFFERED)
    val effects: Flow<DayDrillDownEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            observeDayDrillDownUseCase(targetDate)
                .catch {
                    _state.update { it.copy(isLoading = false) }
                }
                .collect { snapshot ->
                    _state.update {
                        it.copy(
                            snapshot = snapshot,
                            isLoading = false,
                        )
                    }
                }
        }
    }

    fun onIntent(intent: DayDrillDownIntent) {
        when (intent) {
            DayDrillDownIntent.OpenOnTodayTab -> {
                _effects.trySend(DayDrillDownEffect.NavigateToTodayTab(targetDate))
            }
        }
    }
}
