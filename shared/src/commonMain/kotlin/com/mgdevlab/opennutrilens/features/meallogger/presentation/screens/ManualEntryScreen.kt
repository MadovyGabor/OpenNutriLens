package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualEntryState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualValidationError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotChipRow
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.edit_meal_portion_label
import com.mgdevlab.opennutrilens.resources.logger_manual_auto_kcal_hint
import com.mgdevlab.opennutrilens.resources.logger_manual_error_grams
import com.mgdevlab.opennutrilens.resources.logger_manual_error_macros
import com.mgdevlab.opennutrilens.resources.logger_manual_error_name
import com.mgdevlab.opennutrilens.resources.logger_manual_name_label
import com.mgdevlab.opennutrilens.resources.logger_manual_name_placeholder
import com.mgdevlab.opennutrilens.resources.logger_manual_save_cta
import com.mgdevlab.opennutrilens.resources.logger_manual_save_template_label
import com.mgdevlab.opennutrilens.resources.logger_manual_save_template_subtitle
import com.mgdevlab.opennutrilens.resources.logger_manual_title
import com.mgdevlab.opennutrilens.resources.logger_unit_g
import com.mgdevlab.opennutrilens.resources.logger_unit_ml
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen clean single-item Manual Entry screen with `g`/`ml` unit toggle,
 * auto-kcal calculation (`4P+4C+9F`), and optional "Save as Template" switch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualEntryScreen(
    selectedSlot: MealSlot,
    manualState: ManualEntryState,
    onIntent: (MealLoggerIntent) -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)
    val amountUnitSuffix = when (manualState.amountUnit) {
        ManualAmountUnit.GRAMS -> stringResource(Res.string.logger_unit_g)
        ManualAmountUnit.MILLILITERS -> stringResource(Res.string.logger_unit_ml)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.logger_manual_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(spacing.touchTargetMin),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.back_label),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                ) {
                    NutriPrimaryButton(
                        text = stringResource(Res.string.logger_manual_save_cta),
                        onClick = { onIntent(MealLoggerIntent.SubmitManualMeal) },
                        isLoading = manualState.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            MealSlotChipRow(
                selectedSlot = selectedSlot,
                onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
            )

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NutriNumberField(
                    value = manualState.amountInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateManualAmount(it)) },
                    label = stringResource(Res.string.edit_meal_portion_label),
                    unitSuffix = amountUnitSuffix,
                    keyboardType = KeyboardType.Decimal,
                    errorMessage = if (manualState.validationError == ManualValidationError.INVALID_GRAMS) {
                        stringResource(Res.string.logger_manual_error_grams)
                    } else {
                        null
                    },
                    modifier = Modifier.weight(1f),
                )

                Row(
                    modifier = Modifier.padding(top = spacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    listOf(
                        ManualAmountUnit.GRAMS to stringResource(Res.string.logger_unit_g),
                        ManualAmountUnit.MILLILITERS to stringResource(Res.string.logger_unit_ml),
                    ).forEach { (unit, label) ->
                        val selected = manualState.amountUnit == unit
                        Surface(
                            onClick = { onIntent(MealLoggerIntent.SelectManualAmountUnit(unit)) },
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = spacing.touchTargetMin),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = spacing.md),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }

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

            if (manualState.validationError == ManualValidationError.INVALID_MACROS) {
                Text(
                    text = stringResource(Res.string.logger_manual_error_macros),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
