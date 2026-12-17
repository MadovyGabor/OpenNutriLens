package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.dashboard.domain.DailySummary
import com.mgdevlab.opennutrilens.features.dashboard.domain.GoalStatus
import com.mgdevlab.opennutrilens.features.dashboard.domain.MacroProgress
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.dashboard_goal_reached_badge
import com.mgdevlab.opennutrilens.resources.dashboard_kcal_left
import com.mgdevlab.opennutrilens.resources.dashboard_kcal_over
import com.mgdevlab.opennutrilens.resources.dashboard_kcal_progress
import com.mgdevlab.opennutrilens.resources.dashboard_macro_progress
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_protein
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Hero daily overview card featuring an animated Calorie Ring at the top (with goal-reached
 * Sage pulse/check or warm over-target indicator) and 3 animated macro progress bars below.
 */
@Composable
fun DailyMacroHeroCard(
    summary: DailySummary,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val statusColors = OpenNutriLensTheme.statusColors

    val calories = summary.calories
    val animatedRingFraction by animateFloatAsState(
        targetValue = calories.clampedFraction,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "calorieRingFraction",
    )

    val isGoalAchieved = calories.status == GoalStatus.ACHIEVED
    val isExceeded = calories.status == GoalStatus.EXCEEDED

    val pulseTransition = rememberInfiniteTransition(label = "goalPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isGoalAchieved) 1.035f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "goalPulseScale",
    )

    val ringColor = when (calories.status) {
        GoalStatus.IN_PROGRESS -> macroColors.calories
        GoalStatus.ACHIEVED -> statusColors.successAccent
        GoalStatus.EXCEEDED -> statusColors.errorAccent
    }

    NutriHeroCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // Optional Sage Goal-Reached badge
            if (isGoalAchieved) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = statusColors.successContainer,
                    modifier = Modifier.scale(pulseScale),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = statusColors.successAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(Res.string.dashboard_goal_reached_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = statusColors.onSuccessContainer,
                        )
                    }
                }
            }

            // Prominent Calorie Ring
            Box(
                modifier = Modifier
                    .size(184.dp)
                    .scale(if (isGoalAchieved) pulseScale else 1f),
                contentAlignment = Alignment.Center,
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 14.dp.toPx()
                    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    if (animatedRingFraction > 0f) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedRingFraction,
                            useCenter = false,
                            style = stroke,
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    modifier = Modifier.padding(horizontal = spacing.lg),
                ) {
                    val primaryReadout = if (isExceeded) {
                        stringResource(Res.string.dashboard_kcal_over, calories.overBy.roundToInt())
                    } else {
                        stringResource(Res.string.dashboard_kcal_left, calories.remainingClamped.roundToInt())
                    }

                    Text(
                        text = primaryReadout,
                        style = MaterialTheme.typography.titleLarge
                            .copy(fontSize = 21.sp, lineHeight = 26.sp)
                            .withTabularFigures(),
                        color = if (isExceeded) {
                            statusColors.errorAccent
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = stringResource(
                            Res.string.dashboard_kcal_progress,
                            calories.consumed.roundToInt(),
                            calories.target.roundToInt(),
                        ),
                        style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // 3 Macro Progress Bars (Protein, Carbs, Fat)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                MacroProgressBarRow(
                    label = stringResource(Res.string.macro_protein),
                    progress = summary.protein,
                    baseAccentColor = macroColors.protein,
                )
                MacroProgressBarRow(
                    label = stringResource(Res.string.macro_carbs),
                    progress = summary.carbs,
                    baseAccentColor = macroColors.carbs,
                )
                MacroProgressBarRow(
                    label = stringResource(Res.string.macro_fat),
                    progress = summary.fat,
                    baseAccentColor = macroColors.fat,
                )
            }
        }
    }
}

@Composable
private fun MacroProgressBarRow(
    label: String,
    progress: MacroProgress,
    baseAccentColor: Color,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors

    val animatedFraction by animateFloatAsState(
        targetValue = progress.clampedFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "macroBar_$label",
    )
    val barColor = if (progress.status == GoalStatus.EXCEEDED) {
        statusColors.errorAccent
    } else {
        baseAccentColor
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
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
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(baseAccentColor, CircleShape),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (progress.status == GoalStatus.ACHIEVED) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = statusColors.successAccent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Text(
                text = stringResource(
                    Res.string.dashboard_macro_progress,
                    progress.consumed.roundToInt(),
                    progress.target.roundToInt(),
                ),
                style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                color = if (progress.status == GoalStatus.EXCEEDED) {
                    statusColors.errorAccent
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }

        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
        )
    }
}
