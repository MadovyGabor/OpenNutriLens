package com.mgdevlab.opennutrilens.features.onboarding.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mgdevlab.opennutrilens.core.designsystem.MacroValueStyle
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.onboarding_plan_bmr_tdee
import com.mgdevlab.opennutrilens.resources.onboarding_plan_creatine_toggle
import com.mgdevlab.opennutrilens.resources.onboarding_plan_daily_target
import com.mgdevlab.opennutrilens.resources.onboarding_plan_goal_context_gain
import com.mgdevlab.opennutrilens.resources.onboarding_plan_goal_context_lose
import com.mgdevlab.opennutrilens.resources.onboarding_plan_goal_context_maintain
import com.mgdevlab.opennutrilens.resources.onboarding_plan_goal_context_recomp
import com.mgdevlab.opennutrilens.resources.onboarding_plan_macro_grams_percent
import com.mgdevlab.opennutrilens.resources.onboarding_plan_macro_split_heading
import com.mgdevlab.opennutrilens.resources.onboarding_plan_water_goal
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import com.mgdevlab.opennutrilens.resources.unit_ml
import com.mgdevlab.opennutrilens.resources.value_with_unit
import kotlin.math.floor
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Animated visualization of the user's personalized daily nutrition targets featuring a goal badge,
 * Terracotta calorie ring, animated P/C/F macro share bars, a Sage hydration pill, and BMR/TDEE context.
 */
@Composable
fun AnimatedPlanSummaryCard(
    plan: NutritionPlan,
    goalType: NutritionGoalType,
    modifier: Modifier = Modifier,
    showCreatineToggle: Boolean = false,
    isTakingCreatine: Boolean = false,
    onToggleCreatine: () -> Unit = {},
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val progress = remember { Animatable(0f) }

    LaunchedEffect(plan.caloriesKcal, plan.proteinG, plan.carbsG, plan.fatG, goalType) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        )
    }

    val kcalUnit = stringResource(Res.string.unit_kcal)
    val gramsUnit = stringResource(Res.string.unit_grams)
    val mlUnit = stringResource(Res.string.unit_ml)

    val goalContextText = goalContextTextFor(goalType)

    val proteinCal = plan.proteinG * 4
    val carbsCal = plan.carbsG * 4
    val fatCal = plan.fatG * 9
    val totalMacroCal = (proteinCal + carbsCal + fatCal).coerceAtLeast(1)

    val percentages = remember(proteinCal, carbsCal, fatCal) {
        allocatePercentages(listOf(proteinCal, carbsCal, fatCal))
    }

    val animatedFraction = progress.value
    val animatedCalories = (plan.caloriesKcal * animatedFraction).roundToInt()

    NutriHeroCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = goalContextText,
                    style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs),
                )
            }

            // Circular Terracotta calorie ring
            Box(
                modifier = Modifier.size(188.dp),
                contentAlignment = Alignment.Center,
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                val activeColor = MaterialTheme.colorScheme.primary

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
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedFraction,
                        useCenter = false,
                        style = stroke,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = stringResource(Res.string.onboarding_plan_daily_target),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = animatedCalories.toString(),
                        style = MaterialTheme.typography.headlineMedium
                            .copy(fontSize = 36.sp, lineHeight = 42.sp)
                            .withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = kcalUnit,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Animated macro progress bars
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Text(
                    text = stringResource(Res.string.onboarding_plan_macro_split_heading),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MacroBarRow(
                    label = stringResource(Res.string.macro_protein),
                    grams = plan.proteinG,
                    gramsUnit = gramsUnit,
                    percentage = percentages[0],
                    shareFraction = (proteinCal.toFloat() / totalMacroCal.toFloat()) * animatedFraction,
                    accentColor = macroColors.protein,
                )
                MacroBarRow(
                    label = stringResource(Res.string.macro_carbs),
                    grams = plan.carbsG,
                    gramsUnit = gramsUnit,
                    percentage = percentages[1],
                    shareFraction = (carbsCal.toFloat() / totalMacroCal.toFloat()) * animatedFraction,
                    accentColor = macroColors.carbs,
                )
                MacroBarRow(
                    label = stringResource(Res.string.macro_fat),
                    grams = plan.fatG,
                    gramsUnit = gramsUnit,
                    percentage = percentages[2],
                    shareFraction = (fatCal.toFloat() / totalMacroCal.toFloat()) * animatedFraction,
                    accentColor = macroColors.fat,
                )
            }

            // Water goal pill (Sage secondaryContainer)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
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
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(Res.string.onboarding_plan_water_goal),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(
                        text = stringResource(Res.string.value_with_unit, plan.waterGoalMl, mlUnit),
                        style = MacroValueStyle,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            if (showCreatineToggle) {
                CreatineTogglePill(
                    checked = isTakingCreatine,
                    onClick = onToggleCreatine,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = stringResource(
                        Res.string.onboarding_plan_bmr_tdee,
                        plan.bmrKcal,
                        plan.tdeeKcal,
                    ),
                    style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                )
            }
        }
    }
}

@Composable
private fun CreatineTogglePill(
    checked: Boolean,
    onClick: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val contentColor = if (checked) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (checked) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (checked) 2.dp else 1.dp,
            color = if (checked) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.touchTargetMin)
            .semantics {
                this.selected = checked
                this.role = Role.Checkbox
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = if (checked) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(Res.string.onboarding_plan_creatine_toggle),
                style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun goalContextTextFor(goalType: NutritionGoalType): String = when (goalType) {
    NutritionGoalType.LOSE_WEIGHT -> stringResource(Res.string.onboarding_plan_goal_context_lose)
    NutritionGoalType.BODY_RECOMP -> stringResource(Res.string.onboarding_plan_goal_context_recomp)
    NutritionGoalType.MAINTAIN -> stringResource(Res.string.onboarding_plan_goal_context_maintain)
    NutritionGoalType.GAIN_MUSCLE -> stringResource(Res.string.onboarding_plan_goal_context_gain)
}

@Composable
private fun MacroBarRow(
    label: String,
    grams: Int,
    gramsUnit: String,
    percentage: Int,
    shareFraction: Float,
    accentColor: Color,
) {
    val spacing = OpenNutriLensTheme.spacing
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
                        .background(accentColor, CircleShape),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stringResource(
                    Res.string.onboarding_plan_macro_grams_percent,
                    grams,
                    gramsUnit,
                    percentage,
                ),
                style = MaterialTheme.typography.titleMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        LinearProgressIndicator(
            progress = { shareFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
        )
    }
}

private fun allocatePercentages(calories: List<Int>): List<Int> {
    val total = calories.sum().coerceAtLeast(1)
    val exact = calories.map { (it.toDouble() / total) * 100.0 }
    val floors = exact.map { floor(it).toInt() }.toMutableList()
    var remainder = 100 - floors.sum()
    val indicesByFraction = exact.indices.sortedByDescending { exact[it] - floors[it] }
    var cursor = 0
    while (remainder > 0 && indicesByFraction.isNotEmpty()) {
        val index = indicesByFraction[cursor % indicesByFraction.size]
        floors[index] += 1
        remainder -= 1
        cursor += 1
    }
    return floors
}
