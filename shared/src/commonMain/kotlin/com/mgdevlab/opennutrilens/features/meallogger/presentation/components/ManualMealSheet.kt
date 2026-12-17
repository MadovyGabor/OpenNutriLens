package com.mgdevlab.opennutrilens.features.meallogger.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meallogger.presentation.IngredientDraftRow
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualSheetState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualValidationError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.edit_meal_portion_label
import com.mgdevlab.opennutrilens.resources.logger_close_cd
import com.mgdevlab.opennutrilens.resources.logger_manual_add_ingredient_btn
import com.mgdevlab.opennutrilens.resources.logger_manual_add_ingredients_toggle
import com.mgdevlab.opennutrilens.resources.logger_manual_auto_kcal_hint
import com.mgdevlab.opennutrilens.resources.logger_manual_error_grams
import com.mgdevlab.opennutrilens.resources.logger_manual_error_ingredients
import com.mgdevlab.opennutrilens.resources.logger_manual_error_macros
import com.mgdevlab.opennutrilens.resources.logger_manual_error_name
import com.mgdevlab.opennutrilens.resources.logger_manual_ingredient_name_label
import com.mgdevlab.opennutrilens.resources.logger_manual_ingredient_remove_cd
import com.mgdevlab.opennutrilens.resources.logger_manual_name_label
import com.mgdevlab.opennutrilens.resources.logger_manual_name_placeholder
import com.mgdevlab.opennutrilens.resources.logger_manual_save_cta
import com.mgdevlab.opennutrilens.resources.logger_manual_save_template_label
import com.mgdevlab.opennutrilens.resources.logger_manual_save_template_subtitle
import com.mgdevlab.opennutrilens.resources.logger_manual_title
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Clean, search-bar-free Manual entry bottom sheet with auto-kcal calculation,
 * optional expandable multi-ingredient composite meal builder, and "Save as Template" switch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualMealSheet(
    selectedSlot: MealSlot,
    manualState: ManualSheetState,
    onIntent: (MealLoggerIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    ModalBottomSheet(
        onDismissRequest = { onIntent(MealLoggerIntent.Dismiss) },
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.section, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.logger_manual_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(
                    onClick = { onIntent(MealLoggerIntent.Dismiss) },
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.logger_close_cd),
                    )
                }
            }

            // Meal slot chips
            MealSlotChipRow(
                selectedSlot = selectedSlot,
                onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
            )

            // Meal name
            val isNameError = manualState.validationError == ManualValidationError.NAME_REQUIRED
            OutlinedTextField(
                value = manualState.name,
                onValueChange = { onIntent(MealLoggerIntent.UpdateManualName(it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                label = { Text(text = stringResource(Res.string.logger_manual_name_label)) },
                placeholder = { Text(text = stringResource(Res.string.logger_manual_name_placeholder)) },
                isError = isNameError,
                supportingText = if (isNameError) {
                    {
                        Text(
                            text = stringResource(Res.string.logger_manual_error_name),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    null
                },
            )

            // Single-item fields (hidden when composite ingredients builder is expanded with rows)
            if (!manualState.isIngredientsExpanded || manualState.ingredients.isEmpty()) {
                NutriNumberField(
                    value = manualState.gramsInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateManualGrams(it)) },
                    label = stringResource(Res.string.edit_meal_portion_label),
                    unitSuffix = gramsUnit,
                    keyboardType = KeyboardType.Decimal,
                    errorMessage = if (manualState.validationError == ManualValidationError.INVALID_GRAMS) {
                        stringResource(Res.string.logger_manual_error_grams)
                    } else {
                        null
                    },
                )

                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        NutriNumberField(
                            value = manualState.proteinInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateManualProtein(it)) },
                            label = stringResource(Res.string.macro_protein),
                            unitSuffix = gramsUnit,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        NutriNumberField(
                            value = manualState.carbsInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateManualCarbs(it)) },
                            label = stringResource(Res.string.macro_carbs),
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
                            value = manualState.fatInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateManualFat(it)) },
                            label = stringResource(Res.string.macro_fat),
                            unitSuffix = gramsUnit,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        NutriNumberField(
                            value = manualState.caloriesInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateManualCalories(it)) },
                            label = stringResource(Res.string.macro_kcal),
                            unitSuffix = kcalUnit,
                            supportingText = if (!manualState.isCaloriesManuallyEdited) {
                                stringResource(Res.string.logger_manual_auto_kcal_hint)
                            } else {
                                null
                            },
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Expandable "+ Add Ingredients" composite builder
            Surface(
                onClick = { onIntent(MealLoggerIntent.ToggleIngredientsExpanded) },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = spacing.touchTargetMin),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.logger_manual_add_ingredients_toggle),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (manualState.isIngredientsExpanded) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = manualState.isIngredientsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    val totalP = manualState.ingredients.sumOf { parseInput(it.proteinInput) }
                    val totalC = manualState.ingredients.sumOf { parseInput(it.carbsInput) }
                    val totalF = manualState.ingredients.sumOf { parseInput(it.fatInput) }
                    val totalKcal = manualState.ingredients.sumOf { row ->
                        row.caloriesInput.trim().replace(',', '.').toDoubleOrNull()
                            ?: MacroCalculator.autoCaloriesKcal(
                                parseInput(row.proteinInput),
                                parseInput(row.carbsInput),
                                parseInput(row.fatInput),
                            )
                    }

                    NutriMacroSummaryRow(
                        caloriesLabel = stringResource(Res.string.macro_kcal),
                        caloriesValue = "${totalKcal.roundToInt()} $kcalUnit",
                        proteinLabel = stringResource(Res.string.macro_protein),
                        proteinValue = "${totalP.roundToInt()} $gramsUnit",
                        carbsLabel = stringResource(Res.string.macro_carbs),
                        carbsValue = "${totalC.roundToInt()} $gramsUnit",
                        fatLabel = stringResource(Res.string.macro_fat),
                        fatValue = "${totalF.roundToInt()} $gramsUnit",
                    )

                    manualState.ingredients.forEach { row ->
                        IngredientDraftCard(
                            row = row,
                            gramsUnit = gramsUnit,
                            kcalUnit = kcalUnit,
                            onIntent = onIntent,
                        )
                    }

                    NutriSecondaryButton(
                        text = stringResource(Res.string.logger_manual_add_ingredient_btn),
                        onClick = { onIntent(MealLoggerIntent.AddIngredientRow) },
                        leadingIcon = Icons.Rounded.Add,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // Save as Template switch
            Surface(
                onClick = { onIntent(MealLoggerIntent.ToggleSaveAsTemplate) },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = spacing.touchTargetMin),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.logger_manual_save_template_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.logger_manual_save_template_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = manualState.saveAsTemplate,
                        onCheckedChange = { onIntent(MealLoggerIntent.ToggleSaveAsTemplate) },
                    )
                }
            }

            // Inline error for macros or ingredients
            val generalError = when (manualState.validationError) {
                ManualValidationError.INVALID_MACROS -> stringResource(Res.string.logger_manual_error_macros)
                ManualValidationError.INVALID_INGREDIENTS -> stringResource(Res.string.logger_manual_error_ingredients)
                else -> null
            }
            if (generalError != null) {
                Text(
                    text = generalError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            NutriPrimaryButton(
                text = stringResource(Res.string.logger_manual_save_cta),
                onClick = { onIntent(MealLoggerIntent.SubmitManualMeal) },
                isLoading = manualState.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

@Composable
private fun IngredientDraftCard(
    row: IngredientDraftRow,
    gramsUnit: String,
    kcalUnit: String,
    onIntent: (MealLoggerIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                OutlinedTextField(
                    value = row.name,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateIngredientName(row.id, it)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    label = { Text(text = stringResource(Res.string.logger_manual_ingredient_name_label)) },
                )
                IconButton(
                    onClick = { onIntent(MealLoggerIntent.RemoveIngredientRow(row.id)) },
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(Res.string.logger_manual_ingredient_remove_cd),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NutriNumberField(
                    value = row.gramsInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateIngredientGrams(row.id, it)) },
                    label = stringResource(Res.string.edit_meal_portion_label),
                    unitSuffix = gramsUnit,
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
                NutriNumberField(
                    value = row.caloriesInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateIngredientCalories(row.id, it)) },
                    label = stringResource(Res.string.macro_kcal),
                    unitSuffix = kcalUnit,
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NutriNumberField(
                    value = row.proteinInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateIngredientProtein(row.id, it)) },
                    label = stringResource(Res.string.macro_protein),
                    unitSuffix = gramsUnit,
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
                NutriNumberField(
                    value = row.carbsInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateIngredientCarbs(row.id, it)) },
                    label = stringResource(Res.string.macro_carbs),
                    unitSuffix = gramsUnit,
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
                NutriNumberField(
                    value = row.fatInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateIngredientFat(row.id, it)) },
                    label = stringResource(Res.string.macro_fat),
                    unitSuffix = gramsUnit,
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun parseInput(input: String): Double =
    input.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
