package com.mgdevlab.opennutrilens.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.logger_manual_section_macros
import com.mgdevlab.opennutrilens.resources.macro_calories_title
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import org.jetbrains.compose.resources.stringResource

/**
 * Unified nutrition-label calories + macros editor composed of uppercase [NutriSectionHeader]s,
 * a single horizontal [NutriCaloriesEditorRowCard], and a stacked [NutriMacrosEditorCard].
 */
@Composable
fun NutriMacroEditorCards(
    caloriesInput: String,
    proteinInput: String,
    carbsInput: String,
    fatInput: String,
    onCaloriesChange: (String) -> Unit,
    onProteinChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onFatChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    caloriesHeaderTrailingText: String? = null,
    caloriesBadgeText: String? = null,
    caloriesBadgeHighlighted: Boolean = true,
    fatImeAction: ImeAction = ImeAction.Done,
    errorText: String? = null,
    embedded: Boolean = false,
) {
    val spacing = OpenNutriLensTheme.spacing
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (embedded) spacing.sm else spacing.lg),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            if (!embedded) {
                NutriSectionHeader(
                    title = stringResource(Res.string.macro_calories_title),
                    trailingText = caloriesHeaderTrailingText,
                )
            }
            NutriCaloriesEditorRowCard(
                caloriesInput = caloriesInput,
                onCaloriesChange = onCaloriesChange,
                badgeText = caloriesBadgeText,
                badgeHighlighted = caloriesBadgeHighlighted,
                imeAction = ImeAction.Next,
                embedded = embedded,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            if (!embedded) {
                NutriSectionHeader(title = stringResource(Res.string.logger_manual_section_macros))
            }
            NutriMacrosEditorCard(
                proteinInput = proteinInput,
                carbsInput = carbsInput,
                fatInput = fatInput,
                onProteinChange = onProteinChange,
                onCarbsChange = onCarbsChange,
                onFatChange = onFatChange,
                fatImeAction = fatImeAction,
                embedded = embedded,
            )
            if (!errorText.isNullOrBlank()) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = spacing.xs),
                )
            }
        }
    }
}

/**
 * Single horizontal calories editor card matching the *Manual Entry* golden standard.
 */
@Composable
fun NutriCaloriesEditorRowCard(
    caloriesInput: String,
    onCaloriesChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeHighlighted: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    embedded: Boolean = false,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val kcalUnit = stringResource(Res.string.unit_kcal)
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }

    NutriSectionCard(
        shape = MaterialTheme.shapes.medium,
        containerColor = if (embedded) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        borderColor = if (embedded) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.xs),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { focusRequester.requestFocus() },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(color = macroColors.calories, shape = CircleShape),
                )
                Text(
                    text = stringResource(Res.string.macro_calories_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = if (badgeHighlighted) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (badgeHighlighted) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp),
                        )
                    }
                }
            }

            NutriInlineNumberPill(
                value = caloriesInput,
                onValueChange = onCaloriesChange,
                unitSuffix = kcalUnit,
                valueColor = macroColors.calories,
                textStyle = MaterialTheme.typography.titleLarge,
                imeAction = imeAction,
                focusRequester = focusRequester,
                modifier = Modifier.widthIn(min = 120.dp),
            )
        }
    }
}

/**
 * Clean nutrition-label card with 3 stacked rows (`Protein`, `Carbs`, `Fat`), colored dots,
 * hairline dividers, and right-aligned [NutriInlineNumberPill] inputs.
 */
@Composable
fun NutriMacrosEditorCard(
    proteinInput: String,
    carbsInput: String,
    fatInput: String,
    onProteinChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onFatChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fatImeAction: ImeAction = ImeAction.Done,
    embedded: Boolean = false,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val gramsUnit = stringResource(Res.string.unit_grams)

    NutriSectionCard(
        shape = MaterialTheme.shapes.medium,
        containerColor = if (embedded) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        borderColor = if (embedded) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        contentPadding = PaddingValues(0.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            NutriMacroEditorRow(
                dotColor = macroColors.protein,
                label = stringResource(Res.string.macro_protein_title),
                value = proteinInput,
                unitSuffix = gramsUnit,
                imeAction = ImeAction.Next,
                onValueChange = onProteinChange,
            )
            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(horizontal = spacing.lg),
            )
            NutriMacroEditorRow(
                dotColor = macroColors.carbs,
                label = stringResource(Res.string.macro_carbs_title),
                value = carbsInput,
                unitSuffix = gramsUnit,
                imeAction = ImeAction.Next,
                onValueChange = onCarbsChange,
            )
            HorizontalDivider(
                color = dividerColor,
                modifier = Modifier.padding(horizontal = spacing.lg),
            )
            NutriMacroEditorRow(
                dotColor = macroColors.fat,
                label = stringResource(Res.string.macro_fat_title),
                value = fatInput,
                unitSuffix = gramsUnit,
                imeAction = fatImeAction,
                onValueChange = onFatChange,
            )
        }
    }
}

@Composable
private fun NutriMacroEditorRow(
    dotColor: Color,
    label: String,
    value: String,
    unitSuffix: String,
    imeAction: ImeAction,
    onValueChange: (String) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { focusRequester.requestFocus() },
            )
            .padding(horizontal = spacing.lg, vertical = spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(color = dotColor, shape = CircleShape),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        NutriInlineNumberPill(
            value = value,
            onValueChange = onValueChange,
            unitSuffix = unitSuffix,
            imeAction = imeAction,
            focusRequester = focusRequester,
            modifier = Modifier.width(96.dp),
        )
    }
}
