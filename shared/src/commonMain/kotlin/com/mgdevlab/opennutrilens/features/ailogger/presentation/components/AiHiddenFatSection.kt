package com.mgdevlab.opennutrilens.features.ailogger.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriInlineNumberPill
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiEditableItem
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_add_hidden_fat
import com.mgdevlab.opennutrilens.resources.ai_logger_delete_item_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_hidden_fat_empty
import com.mgdevlab.opennutrilens.resources.ai_logger_hidden_fat_title
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Dedicated hidden fat / cooking oil section below Ingredients with 1-tap removal and an always
 * available "+ Add hidden fat" button.
 */
@Composable
fun AiHiddenFatSection(
    hiddenFats: List<AiEditableItem>,
    onGramsChange: (itemId: String, rawGrams: String) -> Unit,
    onDeleteItem: (itemId: String) -> Unit,
    onAddHiddenFat: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    NutriSectionCard(
        modifier = modifier,
        contentPadding = PaddingValues(spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            if (showHeader) {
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
                            tint = macroColors.fat,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(Res.string.ai_logger_hidden_fat_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    NutriTextAction(
                        text = stringResource(Res.string.ai_logger_add_hidden_fat),
                        onClick = onAddHiddenFat,
                        leadingIcon = Icons.Rounded.Add,
                        contentColor = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (hiddenFats.isEmpty()) {
                Text(
                    text = stringResource(Res.string.ai_logger_hidden_fat_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = spacing.xs),
                )
            } else {
                hiddenFats.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        )
                    }
                    HiddenFatRow(
                        item = item,
                        gramsUnit = gramsUnit,
                        kcalUnit = kcalUnit,
                        onGramsChange = { onGramsChange(item.id, it) },
                        onDelete = { onDeleteItem(item.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HiddenFatRow(
    item: AiEditableItem,
    gramsUnit: String,
    kcalUnit: String,
    onGramsChange: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors

    var gramsText by remember(item.id) { mutableStateOf(formatCompactNumber(item.grams)) }
    LaunchedEffect(item.grams) {
        val parsed = parseDecimalInput(gramsText)
        if (parsed == null || kotlin.math.abs(parsed - item.grams) > 0.05) {
            gramsText = formatCompactNumber(item.grams)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${item.caloriesKcal.roundToInt()} $kcalUnit · ${stringResource(Res.string.macro_fat)} ${formatCompactNumber(item.fatG)}$gramsUnit",
                style = MaterialTheme.typography.labelSmall.withTabularFigures(),
                color = macroColors.fat,
                maxLines = 1,
            )
        }

        NutriInlineNumberPill(
            value = gramsText,
            onValueChange = { raw ->
                val clean = sanitizeDecimalInput(raw)
                gramsText = clean
                onGramsChange(clean)
            },
            unitSuffix = gramsUnit,
            imeAction = ImeAction.Done,
            minPillWidth = 72.dp,
            maxInputWidth = 46.dp,
            horizontalPadding = spacing.sm,
        )

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(spacing.touchTargetMin),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(Res.string.ai_logger_delete_item_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
