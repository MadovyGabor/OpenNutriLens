package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriStackedProgressBar
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyConsumedMacros
import com.mgdevlab.opennutrilens.features.meallogger.domain.DailyMacroTargets
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroTotals
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.logger_detail_daily_impact_title
import com.mgdevlab.opennutrilens.resources.logger_detail_impact_of_grams
import com.mgdevlab.opennutrilens.resources.logger_detail_impact_of_kcal
import com.mgdevlab.opennutrilens.resources.macro_calories_title
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Calm high-contrast card displaying 4 horizontal stacked 2-segment progress bars
 * (Calories, Protein, Carbs, Fat): muted segment = consumed today; vivid segment = this food.
 */
@Composable
fun DailyIntakeImpactCard(
    macros: MacroTotals,
    dailyConsumed: DailyConsumedMacros,
    dailyTargets: DailyMacroTargets,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    NutriSectionCard(
        shape = MaterialTheme.shapes.large,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            NutriSectionHeader(
                title = stringResource(Res.string.logger_detail_daily_impact_title),
            )

            StackedImpactBarRow(
                label = stringResource(Res.string.macro_calories_title),
                consumed = dailyConsumed.caloriesKcal,
                added = macros.caloriesKcal,
                target = dailyTargets.caloriesKcal,
                macroColor = macroColors.calories,
                addedText = "+${macros.caloriesKcal.roundToInt()} $kcalUnit",
                contextText = "(+${computePercent(macros.caloriesKcal, dailyTargets.caloriesKcal)}%) · ${
                    stringResource(Res.string.logger_detail_impact_of_kcal, dailyTargets.caloriesKcal)
                }",
            )
            StackedImpactBarRow(
                label = stringResource(Res.string.macro_protein_title),
                consumed = dailyConsumed.proteinG,
                added = macros.proteinG,
                target = dailyTargets.proteinG,
                macroColor = macroColors.protein,
                addedText = "+${formatMacroOneDecimal(macros.proteinG)} $gramsUnit",
                contextText = "(+${computePercent(macros.proteinG, dailyTargets.proteinG)}%) · ${
                    stringResource(Res.string.logger_detail_impact_of_grams, dailyTargets.proteinG)
                }",
            )
            StackedImpactBarRow(
                label = stringResource(Res.string.macro_carbs_title),
                consumed = dailyConsumed.carbsG,
                added = macros.carbsG,
                target = dailyTargets.carbsG,
                macroColor = macroColors.carbs,
                addedText = "+${formatMacroOneDecimal(macros.carbsG)} $gramsUnit",
                contextText = "(+${computePercent(macros.carbsG, dailyTargets.carbsG)}%) · ${
                    stringResource(Res.string.logger_detail_impact_of_grams, dailyTargets.carbsG)
                }",
            )
            StackedImpactBarRow(
                label = stringResource(Res.string.macro_fat_title),
                consumed = dailyConsumed.fatG,
                added = macros.fatG,
                target = dailyTargets.fatG,
                macroColor = macroColors.fat,
                addedText = "+${formatMacroOneDecimal(macros.fatG)} $gramsUnit",
                contextText = "(+${computePercent(macros.fatG, dailyTargets.fatG)}%) · ${
                    stringResource(Res.string.logger_detail_impact_of_grams, dailyTargets.fatG)
                }",
            )
        }
    }
}

@Composable
private fun StackedImpactBarRow(
    label: String,
    consumed: Double,
    added: Double,
    target: Int,
    macroColor: Color,
    addedText: String,
    contextText: String,
) {
    val spacing = OpenNutriLensTheme.spacing
    val statusColors = OpenNutriLensTheme.statusColors
    val safeTarget = target.coerceAtLeast(1).toDouble()
    val isOverLimit = (consumed + added) > target && target > 0
    val addedColor = if (isOverLimit) statusColors.errorAccent else macroColor

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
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
                        .size(8.dp)
                        .background(color = macroColor, shape = CircleShape),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = addedText,
                    style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
                    color = if (isOverLimit) {
                        statusColors.errorAccent
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
                Text(
                    text = contextText,
                    style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        NutriStackedProgressBar(
            consumedFraction = (consumed / safeTarget).toFloat(),
            totalFraction = ((consumed + added) / safeTarget).toFloat(),
            baseColor = macroColor,
            addedColor = addedColor,
        )
    }
}

private fun computePercent(value: Double, target: Int): Int =
    if (target > 0) ((value / target) * 100.0).roundToInt().coerceAtLeast(0) else 0

private fun formatMacroOneDecimal(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.roundToInt().toString()
    } else {
        rounded.toString()
    }
}
