package com.mgdevlab.opennutrilens.features.statistics.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.statistics.domain.StatisticsRangeSummary
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.macro_carbs_short
import com.mgdevlab.opennutrilens.resources.macro_fat_short
import com.mgdevlab.opennutrilens.resources.macro_protein_short
import com.mgdevlab.opennutrilens.resources.stats_kpi_avg_kcal
import com.mgdevlab.opennutrilens.resources.stats_kpi_avg_water
import com.mgdevlab.opennutrilens.resources.stats_kpi_on_target
import com.mgdevlab.opennutrilens.resources.stats_kpi_tolerance_hint
import com.mgdevlab.opennutrilens.resources.stats_no_data_dash
import com.mgdevlab.opennutrilens.resources.stats_unit_grams
import com.mgdevlab.opennutrilens.resources.stats_unit_kcal
import com.mgdevlab.opennutrilens.resources.stats_unit_ml
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Hero summary KPI card inside the Statistics tab showing logged-days-only averages for calories,
 * days on target (±10%), water intake, and a compact P / C / F average strip.
 */
@Composable
fun StatsKpiSummaryCard(
    summary: StatisticsRangeSummary,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val statusColors = OpenNutriLensTheme.statusColors
    val dash = stringResource(Res.string.stats_no_data_dash)

    val avgKcalText = summary.avgCaloriesKcal?.roundToInt()?.toString() ?: dash
    val onTargetText = if (summary.loggedDaysCount > 0) {
        "${summary.daysOnTarget} / ${summary.loggedDaysCount}"
    } else {
        dash
    }
    val avgWaterText = summary.avgWaterMl?.toString() ?: dash

    NutriHeroCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                KpiColumn(
                    label = stringResource(Res.string.stats_kpi_avg_kcal),
                    value = avgKcalText,
                    unit = if (summary.avgCaloriesKcal != null) stringResource(Res.string.stats_unit_kcal) else null,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                KpiColumn(
                    label = stringResource(Res.string.stats_kpi_on_target),
                    value = onTargetText,
                    unit = stringResource(Res.string.stats_kpi_tolerance_hint),
                    valueColor = if (summary.daysOnTarget > 0) {
                        statusColors.successAccent
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
                KpiColumn(
                    label = stringResource(Res.string.stats_kpi_avg_water),
                    value = avgWaterText,
                    unit = if (summary.avgWaterMl != null) stringResource(Res.string.stats_unit_ml) else null,
                    valueColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            )

            val macros = summary.macroBreakdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MacroAvgDotItem(
                    dotColor = macroColors.protein,
                    label = stringResource(Res.string.macro_protein_short),
                    value = if (macros != null) {
                        stringResource(Res.string.stats_unit_grams, macros.avgProteinG.roundToInt())
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f),
                )
                MacroAvgDotItem(
                    dotColor = macroColors.carbs,
                    label = stringResource(Res.string.macro_carbs_short),
                    value = if (macros != null) {
                        stringResource(Res.string.stats_unit_grams, macros.avgCarbsG.roundToInt())
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f),
                )
                MacroAvgDotItem(
                    dotColor = macroColors.fat,
                    label = stringResource(Res.string.macro_fat_short),
                    value = if (macros != null) {
                        stringResource(Res.string.stats_unit_grams, macros.avgFatG.roundToInt())
                    } else {
                        dash
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun KpiColumn(
    label: String,
    value: String,
    unit: String?,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge
                .copy(fontWeight = FontWeight.Bold)
                .withTabularFigures(),
            color = valueColor,
            maxLines = 1,
        )
        if (unit != null) {
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MacroAvgDotItem(
    dotColor: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color = dotColor, shape = CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = spacing.xs),
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
                .copy(fontWeight = FontWeight.SemiBold)
                .withTabularFigures(),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = spacing.xs),
            maxLines = 1,
        )
    }
}
