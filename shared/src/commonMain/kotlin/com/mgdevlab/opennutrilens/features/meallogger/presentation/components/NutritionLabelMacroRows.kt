package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriInlineNumberPill
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import org.jetbrains.compose.resources.stringResource

/**
 * Clean nutrition-label card with 3 stacked rows (`Protein`, `Carbs`, `Fat`), colored dots,
 * hairline dividers, and right-aligned [NutriInlineNumberPill] inputs.
 */
@Composable
fun NutritionLabelMacroCard(
    proteinInput: String,
    carbsInput: String,
    fatInput: String,
    onProteinChange: (String) -> Unit,
    onCarbsChange: (String) -> Unit,
    onFatChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fatImeAction: ImeAction = ImeAction.Done,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val gramsUnit = stringResource(Res.string.unit_grams)

    NutriSectionCard(
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            NutritionLabelMacroRow(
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
            NutritionLabelMacroRow(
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
            NutritionLabelMacroRow(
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
private fun NutritionLabelMacroRow(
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
