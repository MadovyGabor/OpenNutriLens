package com.mgdevlab.opennutrilens.features.statistics.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.statistics.domain.MacroBreakdownSummary
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.stats_macro_comparison
import com.mgdevlab.opennutrilens.resources.stats_section_macros
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Yazio-inspired macro breakdown card showing average caloric split (proportional 3-segment bar)
 * and gram-level comparison against daily targets.
 */
@Composable
fun MacroBreakdownCard(
    breakdown: MacroBreakdownSummary,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val totalPct = (breakdown.proteinSharePct + breakdown.carbsSharePct + breakdown.fatSharePct).coerceAtLeast(1)

    NutriSectionCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Text(
                text = stringResource(Res.string.stats_section_macros),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // Proportional 3-segment caloric share bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (breakdown.proteinSharePct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(breakdown.proteinSharePct.toFloat() / totalPct.toFloat())
                            .fillMaxHeight()
                            .background(macroColors.protein),
                    )
                }
                if (breakdown.carbsSharePct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(breakdown.carbsSharePct.toFloat() / totalPct.toFloat())
                            .fillMaxHeight()
                            .background(macroColors.carbs),
                    )
                }
                if (breakdown.fatSharePct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(breakdown.fatSharePct.toFloat() / totalPct.toFloat())
                            .fillMaxHeight()
                            .background(macroColors.fat),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                MacroComparisonRow(
                    label = stringResource(Res.string.macro_protein_title),
                    color = macroColors.protein,
                    avgGrams = breakdown.avgProteinG,
                    targetGrams = breakdown.avgTargetProteinG,
                    sharePct = breakdown.proteinSharePct,
                )
                MacroComparisonRow(
                    label = stringResource(Res.string.macro_carbs_title),
                    color = macroColors.carbs,
                    avgGrams = breakdown.avgCarbsG,
                    targetGrams = breakdown.avgTargetCarbsG,
                    sharePct = breakdown.carbsSharePct,
                )
                MacroComparisonRow(
                    label = stringResource(Res.string.macro_fat_title),
                    color = macroColors.fat,
                    avgGrams = breakdown.avgFatG,
                    targetGrams = breakdown.avgTargetFatG,
                    sharePct = breakdown.fatSharePct,
                )
            }
        }
    }
}

@Composable
private fun MacroComparisonRow(
    label: String,
    color: Color,
    avgGrams: Double,
    targetGrams: Double,
    sharePct: Int,
) {
    val spacing = OpenNutriLensTheme.spacing
    val fraction = if (targetGrams > 0.0) (avgGrams / targetGrams).toFloat().coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(color = color, shape = CircleShape),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = stringResource(
                    Res.string.stats_macro_comparison,
                    avgGrams.roundToInt(),
                    targetGrams.roundToInt(),
                    sharePct,
                ),
                style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}
