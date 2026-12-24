package com.mgdevlab.opennutrilens.features.ailogger.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriInlineNumberPill
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiEditableItem
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.ai_logger_delete_item_cd
import com.mgdevlab.opennutrilens.resources.ai_logger_manual_override_toggle
import com.mgdevlab.opennutrilens.resources.ai_logger_overridden_badge
import com.mgdevlab.opennutrilens.resources.ai_logger_reset_proportional
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Collapsible MacroFactor-inspired ingredient row with right-aligned gram pill for instant
 * proportional scaling and progressive-disclosure manual macro override.
 */
@Composable
fun AiIngredientRow(
    item: AiEditableItem,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onGramsChange: (String) -> Unit,
    onManualMacrosChange: (calories: Double, protein: Double, carbs: Double, fat: Double) -> Unit,
    onResetOverride: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    var gramsText by remember(item.id) { mutableStateOf(formatCompactNumber(item.grams)) }
    LaunchedEffect(item.grams) {
        val currentParsed = parseDecimalInput(gramsText)
        if (currentParsed == null || kotlin.math.abs(currentParsed - item.grams) > 0.05) {
            gramsText = formatCompactNumber(item.grams)
        }
    }

    var kcalText by remember(item.id, isExpanded) { mutableStateOf(formatCompactNumber(item.caloriesKcal)) }
    var proteinText by remember(item.id, isExpanded) { mutableStateOf(formatCompactNumber(item.proteinG)) }
    var carbsText by remember(item.id, isExpanded) { mutableStateOf(formatCompactNumber(item.carbsG)) }
    var fatText by remember(item.id, isExpanded) { mutableStateOf(formatCompactNumber(item.fatG)) }

    LaunchedEffect(item.caloriesKcal, item.proteinG, item.carbsG, item.fatG) {
        if (!isExpanded) {
            kcalText = formatCompactNumber(item.caloriesKcal)
            proteinText = formatCompactNumber(item.proteinG)
            carbsText = formatCompactNumber(item.carbsG)
            fatText = formatCompactNumber(item.fatG)
        }
    }

    NutriSectionCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = spacing.md, vertical = spacing.sm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (item.isMacroOverridden) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = stringResource(Res.string.ai_logger_overridden_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${item.caloriesKcal.roundToInt()} $kcalUnit",
                        style = MaterialTheme.typography.labelMedium
                            .copy(fontWeight = FontWeight.SemiBold)
                            .withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    MacroDotValue(color = macroColors.protein, value = "${formatCompactNumber(item.proteinG)}$gramsUnit")
                    MacroDotValue(color = macroColors.carbs, value = "${formatCompactNumber(item.carbsG)}$gramsUnit")
                    MacroDotValue(color = macroColors.fat, value = "${formatCompactNumber(item.fatG)}$gramsUnit")
                }
            }

            NutriInlineNumberPill(
                value = gramsText,
                onValueChange = { raw ->
                    val sanitized = sanitizeDecimalInput(raw)
                    gramsText = sanitized
                    onGramsChange(sanitized)
                },
                unitSuffix = gramsUnit,
                imeAction = ImeAction.Done,
                minPillWidth = 72.dp,
                maxInputWidth = 46.dp,
                horizontalPadding = spacing.sm,
            )

            Icon(
                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = stringResource(Res.string.ai_logger_manual_override_toggle),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Text(
                    text = stringResource(Res.string.ai_logger_manual_override_toggle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                fun pushManualUpdate(
                    kcal: String = kcalText,
                    p: String = proteinText,
                    c: String = carbsText,
                    f: String = fatText,
                ) {
                    onManualMacrosChange(
                        parseDecimalInput(kcal) ?: item.caloriesKcal,
                        parseDecimalInput(p) ?: item.proteinG,
                        parseDecimalInput(c) ?: item.carbsG,
                        parseDecimalInput(f) ?: item.fatG,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    NutriNumberField(
                        value = kcalText,
                        onValueChange = { raw ->
                            val clean = sanitizeDecimalInput(raw)
                            kcalText = clean
                            pushManualUpdate(kcal = clean)
                        },
                        label = stringResource(Res.string.macro_kcal),
                        unitSuffix = kcalUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    NutriNumberField(
                        value = proteinText,
                        onValueChange = { raw ->
                            val clean = sanitizeDecimalInput(raw)
                            proteinText = clean
                            pushManualUpdate(p = clean)
                        },
                        label = stringResource(Res.string.macro_protein),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    NutriNumberField(
                        value = carbsText,
                        onValueChange = { raw ->
                            val clean = sanitizeDecimalInput(raw)
                            carbsText = clean
                            pushManualUpdate(c = clean)
                        },
                        label = stringResource(Res.string.macro_carbs),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    NutriNumberField(
                        value = fatText,
                        onValueChange = { raw ->
                            val clean = sanitizeDecimalInput(raw)
                            fatText = clean
                            pushManualUpdate(f = clean)
                        },
                        label = stringResource(Res.string.macro_fat),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.isMacroOverridden) {
                        NutriTextAction(
                            text = stringResource(Res.string.ai_logger_reset_proportional),
                            onClick = onResetOverride,
                            leadingIcon = Icons.Rounded.RestartAlt,
                        )
                    } else {
                        Box(modifier = Modifier)
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(spacing.touchTargetMin),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(Res.string.ai_logger_delete_item_cd),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroDotValue(
    color: Color,
    value: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color = color, shape = CircleShape),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.withTabularFigures(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

internal fun sanitizeDecimalInput(input: String): String {
    val normalized = input.replace(',', '.')
    val builder = StringBuilder()
    var hasDot = false
    for (ch in normalized) {
        when {
            ch.isDigit() -> builder.append(ch)
            ch == '.' && !hasDot -> {
                hasDot = true
                builder.append(ch)
            }
        }
    }
    return builder.toString().take(8)
}

internal fun parseDecimalInput(input: String): Double? =
    input.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

internal fun formatCompactNumber(value: Double): String {
    if (!value.isFinite()) return "0"
    val rounded = (value * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.roundToInt().toString()
    } else {
        rounded.toString()
    }
}
