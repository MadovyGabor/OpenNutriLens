package com.mgdevlab.opennutrilens.features.statistics.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.statistics.domain.CalorieAdherenceStatus
import com.mgdevlab.opennutrilens.features.statistics.domain.StatisticsRangeSummary
import com.mgdevlab.opennutrilens.features.statistics.domain.StatsTimeRange
import com.mgdevlab.opennutrilens.features.statistics.presentation.components.MacroBreakdownCard
import com.mgdevlab.opennutrilens.features.statistics.presentation.components.StatsBarChart
import com.mgdevlab.opennutrilens.features.statistics.presentation.components.StatsChartBar
import com.mgdevlab.opennutrilens.features.statistics.presentation.components.StatsKpiSummaryCard
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
import com.mgdevlab.opennutrilens.resources.date_picker_confirm
import com.mgdevlab.opennutrilens.resources.stats_chart_tap_hint
import com.mgdevlab.opennutrilens.resources.stats_empty_range_subtitle
import com.mgdevlab.opennutrilens.resources.stats_empty_range_title
import com.mgdevlab.opennutrilens.resources.stats_hydration_empty
import com.mgdevlab.opennutrilens.resources.stats_hydration_goal_days
import com.mgdevlab.opennutrilens.resources.stats_jump_current
import com.mgdevlab.opennutrilens.resources.stats_next_period_cd
import com.mgdevlab.opennutrilens.resources.stats_pick_day_cd
import com.mgdevlab.opennutrilens.resources.stats_prev_period_cd
import com.mgdevlab.opennutrilens.resources.stats_range_month
import com.mgdevlab.opennutrilens.resources.stats_range_week
import com.mgdevlab.opennutrilens.resources.stats_section_calories
import com.mgdevlab.opennutrilens.resources.stats_section_hydration
import com.mgdevlab.opennutrilens.resources.stats_target_label_kcal
import com.mgdevlab.opennutrilens.resources.stats_target_label_ml
import com.mgdevlab.opennutrilens.resources.stats_title
import com.mgdevlab.opennutrilens.resources.weekday_fri_short
import com.mgdevlab.opennutrilens.resources.weekday_mon_short
import com.mgdevlab.opennutrilens.resources.weekday_sat_short
import com.mgdevlab.opennutrilens.resources.weekday_sun_short
import com.mgdevlab.opennutrilens.resources.weekday_thu_short
import com.mgdevlab.opennutrilens.resources.weekday_tue_short
import com.mgdevlab.opennutrilens.resources.weekday_wed_short
import kotlin.math.roundToInt
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Koin-wired entry point for the Statistics & History tab hosted inside the Dashboard shell.
 */
@Composable
fun StatsRouteScreen(
    onOpenDayDrillDown: (LocalDate) -> Unit,
    viewModel: StatsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is StatsEffect.NavigateToDayDrillDown -> onOpenDayDrillDown(effect.date)
            }
        }
    }

    StatsScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

/**
 * Stateless Statistics & History screen following *Terracotta & Sage* tokens and Mobbin-inspired
 * iOS analytics patterns (Apple Fitness, Bevel, Yazio, Tonal).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    state: StatsState,
    onIntent: (StatsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header row: Title + bounded calendar drill-down button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = spacing.lg, end = spacing.xs, top = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.stats_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )

            IconButton(
                onClick = { onIntent(StatsIntent.OpenDatePicker) },
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = stringResource(Res.string.stats_pick_day_cd),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Segmented Week | Month switcher
        RangeSegmentedToggle(
            selectedRange = state.timeRange,
            onSelectRange = { onIntent(StatsIntent.SelectTimeRange(it)) },
            modifier = Modifier.padding(horizontal = spacing.lg, vertical = spacing.xs),
        )

        // < [start – end] > period stepping bar
        PeriodStepperRow(
            timeRange = state.timeRange,
            startDate = state.startDate,
            endDate = state.endDate,
            canStepPrevious = state.canStepPrevious,
            canStepNext = state.canStepNext,
            isCurrentWindow = state.isCurrentWindow,
            onPrevious = { onIntent(StatsIntent.PreviousPeriod) },
            onNext = { onIntent(StatsIntent.NextPeriod) },
            onJumpCurrent = { onIntent(StatsIntent.JumpToCurrentPeriod) },
            modifier = Modifier.padding(horizontal = spacing.sm),
        )

        val summary = state.summary
        if (state.isLoading || summary == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = spacing.lg,
                    end = spacing.lg,
                    top = spacing.sm,
                    bottom = spacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                item(key = "stats_kpi") {
                    StatsKpiSummaryCard(summary = summary)
                }

                if (summary.loggedDaysCount == 0 && summary.waterLoggedDaysCount == 0) {
                    item(key = "stats_empty") {
                        StatsEmptyRangeCard()
                    }
                }

                item(key = "stats_calories") {
                    CalorieBarChartCard(
                        summary = summary,
                        onBarClick = { date -> onIntent(StatsIntent.SelectDayBar(date)) },
                    )
                }

                val breakdown = summary.macroBreakdown
                if (breakdown != null) {
                    item(key = "stats_macros") {
                        MacroBreakdownCard(breakdown = breakdown)
                    }
                }

                item(key = "stats_hydration") {
                    HydrationBarChartCard(
                        summary = summary,
                        onBarClick = { date -> onIntent(StatsIntent.SelectDayBar(date)) },
                    )
                }
            }
        }
    }

    if (state.showDatePicker) {
        val selectableDates = remember(state.minDate, state.today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = Instant.fromEpochMilliseconds(utcTimeMillis)
                        .toLocalDateTime(TimeZone.UTC)
                        .date
                    return date in state.minDate..state.today
                }

                override fun isSelectableYear(year: Int): Boolean =
                    year in state.minDate.year..state.today.year
            }
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.today.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            yearRange = state.minDate.year..state.today.year,
            selectableDates = selectableDates,
        )
        DatePickerDialog(
            onDismissRequest = { onIntent(StatsIntent.DismissDatePicker) },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.fromEpochMilliseconds(millis)
                                .toLocalDateTime(TimeZone.UTC)
                                .date
                            onIntent(StatsIntent.PickDateForDrillDown(picked))
                        } ?: onIntent(StatsIntent.DismissDatePicker)
                    },
                ) {
                    Text(text = stringResource(Res.string.date_picker_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(StatsIntent.DismissDatePicker) }) {
                    Text(text = stringResource(Res.string.date_picker_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun RangeSegmentedToggle(
    selectedRange: StatsTimeRange,
    onSelectRange: (StatsTimeRange) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            RangeTogglePill(
                label = stringResource(Res.string.stats_range_week),
                isSelected = selectedRange == StatsTimeRange.WEEK,
                onClick = { onSelectRange(StatsTimeRange.WEEK) },
                modifier = Modifier.weight(1f),
            )
            RangeTogglePill(
                label = stringResource(Res.string.stats_range_month),
                isSelected = selectedRange == StatsTimeRange.MONTH,
                onClick = { onSelectRange(StatsTimeRange.MONTH) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RangeTogglePill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = isSelected },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (isSelected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun PeriodStepperRow(
    timeRange: StatsTimeRange,
    startDate: LocalDate,
    endDate: LocalDate,
    canStepPrevious: Boolean,
    canStepNext: Boolean,
    isCurrentWindow: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onJumpCurrent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val rangeLabel = when (timeRange) {
        StatsTimeRange.WEEK -> "${formatMonthDay(startDate)} – ${formatMonthDay(endDate)}"
        StatsTimeRange.MONTH -> "${startDate.year}.${startDate.month.number.toString().padStart(2, '0')}."
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onPrevious,
                enabled = canStepPrevious,
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(Res.string.stats_prev_period_cd),
                    tint = if (canStepPrevious) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }

            Text(
                text = rangeLabel,
                style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onBackground,
            )

            IconButton(
                onClick = onNext,
                enabled = canStepNext,
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(Res.string.stats_next_period_cd),
                    tint = if (canStepNext) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    },
                )
            }
        }

        AnimatedVisibility(visible = !isCurrentWindow) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.stats_jump_current),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button, onClick = onJumpCurrent)
                        .padding(horizontal = spacing.md, vertical = spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun CalorieBarChartCard(
    summary: StatisticsRangeSummary,
    onBarClick: (LocalDate) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    val macroColors = OpenNutriLensTheme.macroColors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    val isWeek = summary.timeRange == StatsTimeRange.WEEK
    val weekdayLabels = mapOf(
        DayOfWeek.MONDAY to stringResource(Res.string.weekday_mon_short),
        DayOfWeek.TUESDAY to stringResource(Res.string.weekday_tue_short),
        DayOfWeek.WEDNESDAY to stringResource(Res.string.weekday_wed_short),
        DayOfWeek.THURSDAY to stringResource(Res.string.weekday_thu_short),
        DayOfWeek.FRIDAY to stringResource(Res.string.weekday_fri_short),
        DayOfWeek.SATURDAY to stringResource(Res.string.weekday_sat_short),
        DayOfWeek.SUNDAY to stringResource(Res.string.weekday_sun_short),
    )

    val bars = summary.days.mapIndexed { index, point ->
        val isInactive = point.isFuture || point.isBeforeMinDate
        val barColor = when (point.adherence) {
            CalorieAdherenceStatus.ON_TARGET -> statusColors.successAccent
            CalorieAdherenceStatus.UNDER_TARGET -> macroColors.calories
            CalorieAdherenceStatus.OVER_TARGET -> statusColors.errorAccent
            CalorieAdherenceStatus.UNLOGGED -> outlineVariant
        }
        val showXLabel = isWeek || shouldShowMonthTick(index, summary.days.size)
        val xLabel = if (isWeek) {
            weekdayLabels[point.date.dayOfWeek].orEmpty()
        } else {
            point.date.day.toString()
        }
        StatsChartBar(
            value = point.caloriesKcal.toFloat(),
            color = barColor,
            xLabel = xLabel,
            isLogged = point.isNutritionLogged,
            isInactive = isInactive,
            isTappable = !isInactive,
            showXLabel = showXLabel,
        )
    }

    NutriSectionCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.stats_section_calories),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            StatsBarChart(
                bars = bars,
                targetValue = summary.avgTargetCaloriesKcal.toFloat(),
                targetLabel = stringResource(
                    Res.string.stats_target_label_kcal,
                    summary.avgTargetCaloriesKcal.roundToInt(),
                ),
                onBarClick = { idx ->
                    summary.days.getOrNull(idx)?.let { onBarClick(it.date) }
                },
            )

            Text(
                text = stringResource(Res.string.stats_chart_tap_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HydrationBarChartCard(
    summary: StatisticsRangeSummary,
    onBarClick: (LocalDate) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val waterColor = MaterialTheme.colorScheme.secondary
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    val isWeek = summary.timeRange == StatsTimeRange.WEEK
    val weekdayLabels = mapOf(
        DayOfWeek.MONDAY to stringResource(Res.string.weekday_mon_short),
        DayOfWeek.TUESDAY to stringResource(Res.string.weekday_tue_short),
        DayOfWeek.WEDNESDAY to stringResource(Res.string.weekday_wed_short),
        DayOfWeek.THURSDAY to stringResource(Res.string.weekday_thu_short),
        DayOfWeek.FRIDAY to stringResource(Res.string.weekday_fri_short),
        DayOfWeek.SATURDAY to stringResource(Res.string.weekday_sat_short),
        DayOfWeek.SUNDAY to stringResource(Res.string.weekday_sun_short),
    )

    val bars = summary.days.mapIndexed { index, point ->
        val isInactive = point.isFuture || point.isBeforeMinDate
        val showXLabel = isWeek || shouldShowMonthTick(index, summary.days.size)
        val xLabel = if (isWeek) {
            weekdayLabels[point.date.dayOfWeek].orEmpty()
        } else {
            point.date.day.toString()
        }
        StatsChartBar(
            value = point.waterMl.toFloat(),
            color = if (point.isWaterLogged) waterColor else outlineVariant,
            xLabel = xLabel,
            isLogged = point.isWaterLogged,
            isInactive = isInactive,
            isTappable = !isInactive,
            showXLabel = showXLabel,
        )
    }

    NutriSectionCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = waterColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(Res.string.stats_section_hydration),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (summary.waterLoggedDaysCount > 0) {
                    Text(
                        text = stringResource(
                            Res.string.stats_hydration_goal_days,
                            summary.hydrationGoalDaysCount,
                            summary.waterLoggedDaysCount,
                        ),
                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                        color = waterColor,
                    )
                }
            }

            if (summary.waterLoggedDaysCount == 0) {
                Text(
                    text = stringResource(Res.string.stats_hydration_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = spacing.sm),
                )
            }

            StatsBarChart(
                bars = bars,
                targetValue = summary.avgTargetWaterMl.toFloat(),
                targetLabel = stringResource(Res.string.stats_target_label_ml, summary.avgTargetWaterMl),
                onBarClick = { idx ->
                    summary.days.getOrNull(idx)?.let { onBarClick(it.date) }
                },
            )
        }
    }
}

@Composable
private fun StatsEmptyRangeCard() {
    val spacing = OpenNutriLensTheme.spacing
    NutriSectionCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Icon(
                imageVector = Icons.Rounded.Insights,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = stringResource(Res.string.stats_empty_range_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.stats_empty_range_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun shouldShowMonthTick(index: Int, totalDays: Int): Boolean {
    val lastIndex = (totalDays - 1).coerceAtLeast(0)
    return index == 0 || index == 7 || index == 14 || index == 21 || index == lastIndex
}

private fun formatMonthDay(date: LocalDate): String {
    val month = date.month.number.toString().padStart(2, '0')
    val day = date.day.toString().padStart(2, '0')
    return "$month.$day."
}
