package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.dashboard.domain.DayBadgeStatus
import com.mgdevlab.opennutrilens.features.dashboard.domain.WeekDayBadge
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_jump_to_today
import com.mgdevlab.opennutrilens.resources.dashboard_next_day
import com.mgdevlab.opennutrilens.resources.dashboard_previous_day
import com.mgdevlab.opennutrilens.resources.dashboard_today
import com.mgdevlab.opennutrilens.resources.dashboard_yesterday
import com.mgdevlab.opennutrilens.resources.weekday_fri_short
import com.mgdevlab.opennutrilens.resources.weekday_mon_short
import com.mgdevlab.opennutrilens.resources.weekday_sat_short
import com.mgdevlab.opennutrilens.resources.weekday_sun_short
import com.mgdevlab.opennutrilens.resources.weekday_thu_short
import com.mgdevlab.opennutrilens.resources.weekday_tue_short
import com.mgdevlab.opennutrilens.resources.weekday_wed_short
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource

/**
 * Top `< Today >` date switcher paired with a compact Monday–Sunday 7-day status strip.
 */
@Composable
fun WeekDayStrip(
    today: LocalDate,
    selectedDate: LocalDate,
    weekDays: List<WeekDayBadge>,
    canGoNextDay: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val yesterday = today.minus(1, DateTimeUnit.DAY)
    val dateHeaderLabel = when (selectedDate) {
        today -> stringResource(Res.string.dashboard_today)
        yesterday -> stringResource(Res.string.dashboard_yesterday)
        else -> formatShortDate(selectedDate)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            // Header row: < Date Label [Today pill] >
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onPreviousDay,
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = stringResource(Res.string.dashboard_previous_day),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Text(
                        text = dateHeaderLabel,
                        style = MaterialTheme.typography.titleLarge.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (selectedDate != today) {
                        Surface(
                            onClick = onJumpToToday,
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 32.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                            ) {
                                Text(
                                    text = stringResource(Res.string.dashboard_jump_to_today),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onNextDay,
                    enabled = canGoNextDay,
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = stringResource(Res.string.dashboard_next_day),
                        tint = if (canGoNextDay) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                        },
                    )
                }
            }

            // 7-day Mon–Sun strip with status dots
            if (weekDays.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    weekDays.forEach { badge ->
                        WeekDayCell(
                            badge = badge,
                            isSelected = badge.date == selectedDate,
                            onClick = { onSelectDate(badge.date) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekDayCell(
    badge: WeekDayBadge,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    val weekdayLabel = shortWeekdayLabel(badge.date.dayOfWeek)

    val containerColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        badge.isToday -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.background
    }
    val dayNumberColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        badge.isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        else -> MaterialTheme.colorScheme.onBackground
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = spacing.touchTargetMin)
            .clip(MaterialTheme.shapes.small)
            .clickable(
                enabled = !badge.isFuture,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { selected = isSelected }
            .padding(vertical = spacing.xs)
            .alpha(if (badge.isFuture) 0.5f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = weekdayLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badge.date.day.toString(),
                style = MaterialTheme.typography.bodyMedium
                    .copy(fontWeight = if (isSelected || badge.isToday) FontWeight.Bold else FontWeight.Medium)
                    .withTabularFigures(),
                color = dayNumberColor,
            )
        }

        // Status dot underneath
        val dotColor = when (badge.status) {
            DayBadgeStatus.EMPTY -> null
            DayBadgeStatus.PARTIAL -> MaterialTheme.colorScheme.primary
            DayBadgeStatus.ACHIEVED -> statusColors.successAccent
            DayBadgeStatus.EXCEEDED -> statusColors.errorAccent
        }
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun shortWeekdayLabel(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> stringResource(Res.string.weekday_mon_short)
    DayOfWeek.TUESDAY -> stringResource(Res.string.weekday_tue_short)
    DayOfWeek.WEDNESDAY -> stringResource(Res.string.weekday_wed_short)
    DayOfWeek.THURSDAY -> stringResource(Res.string.weekday_thu_short)
    DayOfWeek.FRIDAY -> stringResource(Res.string.weekday_fri_short)
    DayOfWeek.SATURDAY -> stringResource(Res.string.weekday_sat_short)
    DayOfWeek.SUNDAY -> stringResource(Res.string.weekday_sun_short)
}

private fun formatShortDate(date: LocalDate): String {
    val month = date.month.number.toString().padStart(2, '0')
    val day = date.day.toString().padStart(2, '0')
    return "${date.year}.$month.$day."
}
