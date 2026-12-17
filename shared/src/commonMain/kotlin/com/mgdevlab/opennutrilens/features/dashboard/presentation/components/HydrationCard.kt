package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.dashboard.domain.HydrationSummary
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_goal_reached
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_history_entry
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_history_toggle
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_minus_250
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_plus_250
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_plus_500
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_progress
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_title
import com.mgdevlab.opennutrilens.resources.dashboard_meal_source_health_connect
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/**
 * Sage-accented daily hydration card positioned below meal sections with animated progress bar,
 * `+250 ml` / `+500 ml` / `-250 ml` quick-action buttons, and a low-emphasis expandable history list.
 */
@Composable
fun HydrationCard(
    hydration: HydrationSummary,
    waterLogs: List<WaterLog>,
    onAddWater: (Int) -> Unit,
    onSubtractWater: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    var isHistoryExpanded by remember { mutableStateOf(false) }

    val animatedFraction by animateFloatAsState(
        targetValue = hydration.clampedFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "hydrationProgress",
    )
    val historyChevronRotation by animateFloatAsState(
        targetValue = if (isHistoryExpanded) 180f else 0f,
        label = "hydrationHistoryChevron",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.section),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(Res.string.dashboard_hydration_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (hydration.isGoalReached) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(Res.string.dashboard_hydration_goal_reached),
                            tint = statusColors.successAccent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(
                        Res.string.dashboard_hydration_progress,
                        hydration.consumedMl,
                        hydration.goalMl,
                    ),
                    style = MacroValueStyle,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }

            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onSubtractWater(250) },
                    enabled = hydration.canSubtract,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hydration.canSubtract) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                    contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.touchTargetMin),
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_hydration_minus_250),
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        color = if (hydration.canSubtract) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        },
                    )
                }

                Button(
                    onClick = { onAddWater(250) },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.touchTargetMin),
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_hydration_plus_250),
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                    )
                }

                Button(
                    onClick = { onAddWater(500) },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = spacing.touchTargetMin),
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_hydration_plus_500),
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                    )
                }
            }

            // Low-emphasis expandable Hydration History toggle
            if (waterLogs.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            role = Role.Button,
                            onClick = { isHistoryExpanded = !isHistoryExpanded },
                        )
                        .padding(vertical = spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_hydration_history_toggle, waterLogs.size),
                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(historyChevronRotation),
                    )
                }

                AnimatedVisibility(visible = isHistoryExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        waterLogs.sortedByDescending { it.loggedAtEpochMs }.forEach { log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(
                                        Res.string.dashboard_hydration_history_entry,
                                        formatWaterTime(log.loggedAtEpochMs),
                                        log.amountMl,
                                    ),
                                    style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                )
                                if (log.isReadOnly) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = log.externalSourceApp?.takeIf { it.isNotBlank() }
                                                ?: stringResource(Res.string.dashboard_meal_source_health_connect),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatWaterTime(epochMs: Long): String {
    val localDateTime = Instant.fromEpochMilliseconds(epochMs)
        .toLocalDateTime(TimeZone.currentSystemDefault())
    val hour = localDateTime.hour.toString().padStart(2, '0')
    val minute = localDateTime.minute.toString().padStart(2, '0')
    return "$hour:$minute"
}
