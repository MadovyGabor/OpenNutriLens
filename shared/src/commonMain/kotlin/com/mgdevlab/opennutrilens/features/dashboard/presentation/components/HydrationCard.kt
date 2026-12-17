package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.dashboard.domain.HydrationSummary
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_goal_reached
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_minus_250
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_plus_250
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_plus_500
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_progress
import com.mgdevlab.opennutrilens.resources.dashboard_hydration_title
import org.jetbrains.compose.resources.stringResource

/**
 * Sage-accented daily hydration card positioned below meal sections with animated progress bar
 * and `+250 ml` / `+500 ml` / `-250 ml` quick-action buttons.
 */
@Composable
fun HydrationCard(
    hydration: HydrationSummary,
    @Suppress("UNUSED_PARAMETER") waterLogs: List<WaterLog> = emptyList(),
    onAddWater: (Int) -> Unit,
    onSubtractWater: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    val animatedFraction by animateFloatAsState(
        targetValue = hydration.clampedFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "hydrationProgress",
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
        }
    }
}
