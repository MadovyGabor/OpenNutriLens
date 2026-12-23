package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriInlineNumberPill
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.presentation.CustomPortionPresetKind
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualEntryState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualValidationError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.NutritionLabelMacroCard
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.logger_composer_manual_dialog_add
import com.mgdevlab.opennutrilens.resources.logger_detail_amount_label
import com.mgdevlab.opennutrilens.resources.logger_manual_badge_auto
import com.mgdevlab.opennutrilens.resources.logger_manual_badge_custom
import com.mgdevlab.opennutrilens.resources.logger_manual_custom_portions_hint
import com.mgdevlab.opennutrilens.resources.logger_manual_custom_portions_label
import com.mgdevlab.opennutrilens.resources.logger_manual_error_custom_portions
import com.mgdevlab.opennutrilens.resources.logger_manual_error_grams
import com.mgdevlab.opennutrilens.resources.logger_manual_error_grams_required_for_portions
import com.mgdevlab.opennutrilens.resources.logger_manual_error_macros
import com.mgdevlab.opennutrilens.resources.logger_manual_error_name
import com.mgdevlab.opennutrilens.resources.logger_manual_name_label
import com.mgdevlab.opennutrilens.resources.logger_manual_name_placeholder
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_add_custom
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_dialog_title
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_name_placeholder
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_large
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_package
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_piece
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_preset_small
import com.mgdevlab.opennutrilens.resources.logger_manual_portion_remove_cd
import com.mgdevlab.opennutrilens.resources.logger_manual_save_cta
import com.mgdevlab.opennutrilens.resources.logger_manual_save_template_label
import com.mgdevlab.opennutrilens.resources.logger_manual_save_template_subtitle
import com.mgdevlab.opennutrilens.resources.logger_manual_section_macros
import com.mgdevlab.opennutrilens.resources.logger_manual_title
import com.mgdevlab.opennutrilens.resources.logger_templates_delete_cancel
import com.mgdevlab.opennutrilens.resources.logger_unit_g
import com.mgdevlab.opennutrilens.resources.logger_unit_ml
import com.mgdevlab.opennutrilens.resources.macro_calories_title
import com.mgdevlab.opennutrilens.resources.unit_kcal
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen nutrition-label style single-item Manual Entry screen with sleek TopAppBar
 * meal-slot dropdown, clean segmented `g | ml` amount row, aligned Calories row with compact
 * `auto`/`custom` badge, stacked macro rows, and "Save as template" toggle.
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
    val macroColors = OpenNutriLensTheme.macroColors
    val kcalUnit = stringResource(Res.string.unit_kcal)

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
                actions = {
                    MealSlotDropdown(
                        selectedSlot = selectedSlot,
                        onSelectSlot = { onIntent(MealLoggerIntent.SelectSlot(it)) },
                        modifier = Modifier.padding(end = spacing.sm),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            NutriBottomActionBar {
                NutriPrimaryButton(
                    text = stringResource(Res.string.logger_manual_save_cta),
                    onClick = { onIntent(MealLoggerIntent.SubmitManualMeal) },
                    isLoading = manualState.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // 1. Name
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.logger_manual_name_label))
                NutriTonalTextField(
                    value = manualState.name,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateManualName(it)) },
                    placeholder = stringResource(Res.string.logger_manual_name_placeholder),
                    isError = manualState.validationError == ManualValidationError.NAME_REQUIRED,
                    errorText = stringResource(Res.string.logger_manual_error_name),
                    imeAction = ImeAction.Next,
                )
            }

            // 2. Amount (inline numeric input + sleek segmented g | ml capsule)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.logger_detail_amount_label))
                NutriSectionCard(
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.xs),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = spacing.touchTargetMin),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (manualState.amountInput.isEmpty()) {
                                Text(
                                    text = "100",
                                    style = MaterialTheme.typography.titleLarge.withTabularFigures(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                )
                            }
                            BasicTextField(
                                value = manualState.amountInput,
                                onValueChange = { onIntent(MealLoggerIntent.UpdateManualAmount(it)) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge.withTabularFigures().copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.padding(start = spacing.md),
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    ManualAmountUnit.GRAMS to stringResource(Res.string.logger_unit_g),
                                    ManualAmountUnit.MILLILITERS to stringResource(Res.string.logger_unit_ml),
                                ).forEach { (unit, label) ->
                                    val selected = manualState.amountUnit == unit
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = spacing.touchTargetMin)
                                            .height(34.dp)
                                            .background(
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                } else {
                                                    Color.Transparent
                                                },
                                                shape = CircleShape,
                                            )
                                            .clickable(
                                                onClick = { onIntent(MealLoggerIntent.SelectManualAmountUnit(unit)) },
                                            )
                                            .padding(horizontal = spacing.md),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (manualState.validationError == ManualValidationError.INVALID_GRAMS) {
                    val gramsErrorRes = if (manualState.saveAsTemplate && manualState.customPortions.isNotEmpty()) {
                        Res.string.logger_manual_error_grams_required_for_portions
                    } else {
                        Res.string.logger_manual_error_grams
                    }
                    Text(
                        text = stringResource(gramsErrorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = spacing.xs),
                    )
                }
            }

            // 3. Calories (aligned horizontally with macro rows below)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.macro_calories_title))
                NutriSectionCard(
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.xs),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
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
                            Surface(
                                shape = CircleShape,
                                color = if (manualState.isCaloriesManuallyEdited) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                            ) {
                                Text(
                                    text = stringResource(
                                        if (manualState.isCaloriesManuallyEdited) {
                                            Res.string.logger_manual_badge_custom
                                        } else {
                                            Res.string.logger_manual_badge_auto
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (manualState.isCaloriesManuallyEdited) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = 2.dp),
                                )
                            }
                        }

                        NutriInlineNumberPill(
                            value = manualState.caloriesInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateManualCalories(it)) },
                            unitSuffix = kcalUnit,
                            valueColor = macroColors.calories,
                            textStyle = MaterialTheme.typography.titleLarge,
                            imeAction = ImeAction.Next,
                            modifier = Modifier.widthIn(min = 120.dp),
                        )
                    }
                }
            }

            // 4. Macros
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.logger_manual_section_macros))
                NutritionLabelMacroCard(
                    proteinInput = manualState.proteinInput,
                    carbsInput = manualState.carbsInput,
                    fatInput = manualState.fatInput,
                    onProteinChange = { onIntent(MealLoggerIntent.UpdateManualProtein(it)) },
                    onCarbsChange = { onIntent(MealLoggerIntent.UpdateManualCarbs(it)) },
                    onFatChange = { onIntent(MealLoggerIntent.UpdateManualFat(it)) },
                    fatImeAction = ImeAction.Done,
                )

                if (manualState.validationError == ManualValidationError.INVALID_MACROS) {
                    Text(
                        text = stringResource(Res.string.logger_manual_error_macros),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = spacing.xs),
                    )
                }
            }

            // 5. Compact "Save as template" toggle row
            NutriSectionCard(
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = spacing.lg, vertical = spacing.md),
                onClick = { onIntent(MealLoggerIntent.ToggleSaveAsTemplate) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = spacing.touchTargetMin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp),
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

            // 6. Progressive disclosure: optional custom portions attached to the saved template
            val activeUnitSuffix = stringResource(
                if (manualState.amountUnit == ManualAmountUnit.MILLILITERS) {
                    Res.string.logger_unit_ml
                } else {
                    Res.string.logger_unit_g
                },
            )
            AnimatedVisibility(visible = manualState.saveAsTemplate) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    NutriSectionHeader(title = stringResource(Res.string.logger_manual_custom_portions_label))
                    NutriSectionCard(
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(
                            horizontal = spacing.lg,
                            vertical = spacing.md,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Text(
                                text = stringResource(Res.string.logger_manual_custom_portions_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            val pieceLabel = stringResource(Res.string.logger_manual_portion_preset_piece)
                            val smallLabel = stringResource(Res.string.logger_manual_portion_preset_small)
                            val largeLabel = stringResource(Res.string.logger_manual_portion_preset_large)
                            val packageLabel = stringResource(Res.string.logger_manual_portion_preset_package)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    pieceLabel to CustomPortionPresetKind.PIECE,
                                    smallLabel to CustomPortionPresetKind.SMALL,
                                    largeLabel to CustomPortionPresetKind.LARGE,
                                    packageLabel to CustomPortionPresetKind.PACKAGE,
                                ).forEach { (chipLabel, kind) ->
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = spacing.touchTargetMin)
                                            .clickable {
                                                onIntent(
                                                    MealLoggerIntent.AddManualCustomPortionPreset(
                                                        label = chipLabel,
                                                        presetKind = kind,
                                                    ),
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            ),
                                            modifier = Modifier.height(36.dp),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = spacing.md),
                                            ) {
                                                Text(
                                                    text = chipLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = spacing.touchTargetMin)
                                        .clickable { onIntent(MealLoggerIntent.OpenCustomPortionDialog) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.height(36.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = spacing.md),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = stringResource(Res.string.logger_manual_portion_add_custom),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                    }
                                }
                            }

                            if (manualState.customPortions.isNotEmpty()) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                )
                                manualState.customPortions.forEachIndexed { index, draft ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 52.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    ) {
                                        Text(
                                            text = draft.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        NutriInlineNumberPill(
                                            value = draft.gramsInput,
                                            onValueChange = { value ->
                                                onIntent(
                                                    MealLoggerIntent.UpdateManualCustomPortionWeight(
                                                        id = draft.id,
                                                        input = value,
                                                    ),
                                                )
                                            },
                                            unitSuffix = activeUnitSuffix,
                                            modifier = Modifier.width(96.dp),
                                        )
                                        IconButton(
                                            onClick = {
                                                onIntent(MealLoggerIntent.RemoveManualCustomPortion(draft.id))
                                            },
                                            modifier = Modifier.size(spacing.touchTargetMin),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(
                                                    Res.string.logger_manual_portion_remove_cd,
                                                ),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (index < manualState.customPortions.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (manualState.validationError == ManualValidationError.INVALID_CUSTOM_PORTIONS) {
                        Text(
                            text = stringResource(Res.string.logger_manual_error_custom_portions),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = spacing.xs),
                        )
                    }
                }
            }
        }
    }

    val dialogDraft = manualState.customPortionDialog
    if (dialogDraft != null) {
        val activeUnitSuffix = stringResource(
            if (manualState.amountUnit == ManualAmountUnit.MILLILITERS) {
                Res.string.logger_unit_ml
            } else {
                Res.string.logger_unit_g
            },
        )
        AlertDialog(
            onDismissRequest = { onIntent(MealLoggerIntent.DismissCustomPortionDialog) },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                Text(text = stringResource(Res.string.logger_manual_portion_dialog_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    NutriTonalTextField(
                        value = dialogDraft.label,
                        onValueChange = { onIntent(MealLoggerIntent.UpdateCustomPortionDialogLabel(it)) },
                        placeholder = stringResource(Res.string.logger_manual_portion_name_placeholder),
                        isError = dialogDraft.isLabelError,
                        errorText = stringResource(Res.string.logger_manual_error_custom_portions),
                        imeAction = ImeAction.Next,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.logger_detail_amount_label),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        NutriInlineNumberPill(
                            value = dialogDraft.gramsInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateCustomPortionDialogWeight(it)) },
                            unitSuffix = activeUnitSuffix,
                            imeAction = ImeAction.Done,
                            modifier = Modifier.width(120.dp),
                        )
                    }
                    if (dialogDraft.isWeightError && !dialogDraft.isLabelError) {
                        Text(
                            text = stringResource(Res.string.logger_manual_error_custom_portions),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onIntent(MealLoggerIntent.ConfirmCustomPortionDialog) }) {
                    Text(text = stringResource(Res.string.logger_composer_manual_dialog_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(MealLoggerIntent.DismissCustomPortionDialog) }) {
                    Text(text = stringResource(Res.string.logger_templates_delete_cancel))
                }
            },
        )
    }
}
