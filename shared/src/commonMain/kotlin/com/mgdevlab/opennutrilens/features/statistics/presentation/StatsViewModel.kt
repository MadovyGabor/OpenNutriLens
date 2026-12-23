package com.mgdevlab.opennutrilens.features.statistics.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveStatisticsRangeUseCase
import com.mgdevlab.opennutrilens.features.statistics.domain.StatsTimeRange
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

/**
 * Unidirectional MVI ViewModel driving the Statistics & History tab.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(
    private val observeStatisticsRangeUseCase: ObserveStatisticsRangeUseCase,
    private val profileRepository: ProfileRepository,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val initialToday: LocalDate = clock.todayIn(timeZoneProvider())
    private val rangeFlow = MutableStateFlow(StatsTimeRange.WEEK)
    private val anchorDateFlow = MutableStateFlow(initialToday)
    private val minDateFlow = MutableStateFlow(initialToday)

    private val _state = MutableStateFlow(
        StatsState(
            today = initialToday,
            minDate = initialToday,
            timeRange = StatsTimeRange.WEEK,
            anchorDate = initialToday,
        ),
    )
    val state: StateFlow<StatsState> = _state.asStateFlow()

    private val _effects = Channel<StatsEffect>(Channel.BUFFERED)
    val effects: Flow<StatsEffect> = _effects.receiveAsFlow()

    init {
        loadMinDate()
        observeRangeSummary()
    }

    fun onIntent(intent: StatsIntent) {
        when (intent) {
            is StatsIntent.SelectTimeRange -> selectTimeRange(intent.timeRange)
            StatsIntent.PreviousPeriod -> stepPeriod(forward = false)
            StatsIntent.NextPeriod -> stepPeriod(forward = true)
            StatsIntent.JumpToCurrentPeriod -> updateAnchorDate(_state.value.today)
            StatsIntent.OpenDatePicker -> _state.update { it.copy(showDatePicker = true) }
            StatsIntent.DismissDatePicker -> _state.update { it.copy(showDatePicker = false) }
            is StatsIntent.PickDateForDrillDown -> {
                val clamped = intent.date.coerceIn(_state.value.minDate, _state.value.today)
                _state.update { it.copy(showDatePicker = false) }
                _effects.trySend(StatsEffect.NavigateToDayDrillDown(clamped))
            }
            is StatsIntent.SelectDayBar -> {
                val current = _state.value
                if (intent.date in current.minDate..current.today) {
                    _effects.trySend(StatsEffect.NavigateToDayDrillDown(intent.date))
                }
            }
        }
    }

    private fun loadMinDate() {
        viewModelScope.launch {
            val today = _state.value.today
            val earliestGoalDate = when (val result = profileRepository.getAllDailyGoals()) {
                is OperationResult.Success -> result.data.minOfOrNull { it.effectiveFromDate }
                is OperationResult.Error -> null
            }
            val resolvedMinDate = earliestGoalDate
                ?: profileRepository.observeProfile()
                    .firstOrNull()
                    ?.let { profile ->
                        Instant.fromEpochMilliseconds(profile.updatedAtEpochMs)
                            .toLocalDateTime(timeZoneProvider())
                            .date
                    }
                ?: today

            val clampedMinDate = if (resolvedMinDate > today) today else resolvedMinDate
            minDateFlow.value = clampedMinDate
            _state.update { current ->
                val adjustedAnchor = current.anchorDate.coerceIn(clampedMinDate, current.today)
                if (adjustedAnchor != current.anchorDate) {
                    anchorDateFlow.value = adjustedAnchor
                }
                current.copy(
                    minDate = clampedMinDate,
                    anchorDate = adjustedAnchor,
                )
            }
        }
    }

    private fun observeRangeSummary() {
        viewModelScope.launch {
            combine(rangeFlow, anchorDateFlow, minDateFlow) { range, anchor, minDate ->
                Triple(range, anchor, minDate)
            }
                .distinctUntilChanged()
                .flatMapLatest { (range, anchor, minDate) ->
                    observeStatisticsRangeUseCase(
                        timeRange = range,
                        anchorDate = anchor,
                        today = _state.value.today,
                        minDate = minDate,
                    )
                }
                .catch {
                    _state.update { it.copy(isLoading = false) }
                }
                .collect { summary ->
                    _state.update { current ->
                        current.copy(
                            summary = summary,
                            isLoading = false,
                        )
                    }
                }
        }
    }

    private fun selectTimeRange(timeRange: StatsTimeRange) {
        if (timeRange == _state.value.timeRange) return
        _state.update { it.copy(timeRange = timeRange) }
        rangeFlow.value = timeRange
    }

    private fun stepPeriod(forward: Boolean) {
        val current = _state.value
        if (!forward && !current.canStepPrevious) return
        if (forward && !current.canStepNext) return

        val candidate = when (current.timeRange) {
            StatsTimeRange.WEEK -> {
                if (forward) {
                    current.anchorDate.plus(7, DateTimeUnit.DAY)
                } else {
                    current.anchorDate.minus(7, DateTimeUnit.DAY)
                }
            }
            StatsTimeRange.MONTH -> {
                val firstOfCurrentMonth = LocalDate(current.anchorDate.year, current.anchorDate.month, 1)
                if (forward) {
                    firstOfCurrentMonth.plus(1, DateTimeUnit.MONTH)
                } else {
                    firstOfCurrentMonth.minus(1, DateTimeUnit.MONTH)
                }
            }
        }
        updateAnchorDate(candidate)
    }

    private fun updateAnchorDate(candidate: LocalDate) {
        val current = _state.value
        val clamped = candidate.coerceIn(current.minDate, current.today)
        if (clamped == current.anchorDate) return
        _state.update { it.copy(anchorDate = clamped) }
        anchorDateFlow.value = clamped
    }
}
