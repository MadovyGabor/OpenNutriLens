package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriAddCustomPortionDialog
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriAmountUnit
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriAmountUnitField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriCustomPortionsCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriEditablePortionRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroEditorCards
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPortionPresetKind
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meallogger.domain.ManualAmountUnit
import com.mgdevlab.opennutrilens.features.meallogger.presentation.CustomPortionPresetKind
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualEntryState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualValidationError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.logger_detail_amount_label
import com.mgdevlab.opennutrilens.resources.logger_manual_badge_auto
import com.mgdevlab.opennutrilens.resources.logger_manual_badge_custom
import com.mgdevlab.opennutrilens.resources.logger_manual_custom_portions_label
import com.mgdevlab.opennutrilens.resources.logger_manual_error_custom_portions
import com.mgdevlab.opennutrilens.resources.logger_manual_error_grams
import com.mgdevlab.opennutrilens.resources.logger_manual_error_grams_required_for_portions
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
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen nutrition-label style single-item Manual Entry screen using shared
 * *Terracotta & Sage* form components ([NutriAmountUnitField], [NutriMacroEditorCards],
 * [NutriCustomPortionsCard], and [NutriAddCustomPortionDialog]).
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
    val activeUnitSuffix = stringResource(
        if (manualState.amountUnit == ManualAmountUnit.MILLILITERS) {
            Res.string.logger_unit_ml
        } else {
            Res.string.logger_unit_g
        },
    )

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

            // 2. Amount (inline numeric input + segmented g | ml capsule)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.logger_detail_amount_label))
                val gramsErrorRes = if (manualState.saveAsTemplate && manualState.customPortions.isNotEmpty()) {
                    Res.string.logger_manual_error_grams_required_for_portions
                } else {
                    Res.string.logger_manual_error_grams
                }
                NutriAmountUnitField(
                    value = manualState.amountInput,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateManualAmount(it)) },
                    selectedUnit = if (manualState.amountUnit == ManualAmountUnit.MILLILITERS) {
                        NutriAmountUnit.MILLILITERS
                    } else {
                        NutriAmountUnit.GRAMS
                    },
                    onSelectUnit = { unit ->
                        onIntent(
                            MealLoggerIntent.SelectManualAmountUnit(
                                if (unit == NutriAmountUnit.MILLILITERS) {
                                    ManualAmountUnit.MILLILITERS
                                } else {
                                    ManualAmountUnit.GRAMS
                                },
                            ),
                        )
                    },
                    placeholder = "100",
                    isError = manualState.validationError == ManualValidationError.INVALID_GRAMS,
                    errorText = stringResource(gramsErrorRes),
                    imeAction = ImeAction.Next,
                )
            }

            // 3 & 4. Calories + Macros
            NutriMacroEditorCards(
                caloriesInput = manualState.caloriesInput,
                proteinInput = manualState.proteinInput,
                carbsInput = manualState.carbsInput,
                fatInput = manualState.fatInput,
                onCaloriesChange = { onIntent(MealLoggerIntent.UpdateManualCalories(it)) },
                onProteinChange = { onIntent(MealLoggerIntent.UpdateManualProtein(it)) },
                onCarbsChange = { onIntent(MealLoggerIntent.UpdateManualCarbs(it)) },
                onFatChange = { onIntent(MealLoggerIntent.UpdateManualFat(it)) },
                caloriesBadgeText = stringResource(
                    if (manualState.isCaloriesManuallyEdited) {
                        Res.string.logger_manual_badge_custom
                    } else {
                        Res.string.logger_manual_badge_auto
                    },
                ),
                caloriesBadgeHighlighted = !manualState.isCaloriesManuallyEdited,
                fatImeAction = ImeAction.Done,
                errorText = if (manualState.validationError == ManualValidationError.INVALID_MACROS) {
                    stringResource(Res.string.logger_manual_error_macros)
                } else {
                    null
                },
            )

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
            AnimatedVisibility(visible = manualState.saveAsTemplate) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    NutriSectionHeader(title = stringResource(Res.string.logger_manual_custom_portions_label))
                    NutriCustomPortionsCard(
                        portions = manualState.customPortions.map { draft ->
                            NutriEditablePortionRow(
                                id = draft.id,
                                label = draft.label,
                                amountInput = draft.gramsInput,
                                isAiSuggested = false,
                            )
                        },
                        unitSuffix = activeUnitSuffix,
                        onAddPreset = { label, kind ->
                            onIntent(
                                MealLoggerIntent.AddManualCustomPortionPreset(
                                    label = label,
                                    presetKind = kind.toManualPresetKind(),
                                ),
                            )
                        },
                        onOpenAddDialog = { onIntent(MealLoggerIntent.OpenCustomPortionDialog) },
                        onAmountChange = { id, value ->
                            onIntent(
                                MealLoggerIntent.UpdateManualCustomPortionWeight(
                                    id = id,
                                    input = value,
                                ),
                            )
                        },
                        onRemove = { id ->
                            onIntent(MealLoggerIntent.RemoveManualCustomPortion(id))
                        },
                        errorText = if (manualState.validationError == ManualValidationError.INVALID_CUSTOM_PORTIONS) {
                            stringResource(Res.string.logger_manual_error_custom_portions)
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    val dialogDraft = manualState.customPortionDialog
    if (dialogDraft != null) {
        NutriAddCustomPortionDialog(
            label = dialogDraft.label,
            amountInput = dialogDraft.gramsInput,
            unitSuffix = activeUnitSuffix,
            isLabelError = dialogDraft.isLabelError,
            isWeightError = dialogDraft.isWeightError,
            onLabelChange = { onIntent(MealLoggerIntent.UpdateCustomPortionDialogLabel(it)) },
            onAmountChange = { onIntent(MealLoggerIntent.UpdateCustomPortionDialogWeight(it)) },
            onConfirm = { onIntent(MealLoggerIntent.ConfirmCustomPortionDialog) },
            onDismiss = { onIntent(MealLoggerIntent.DismissCustomPortionDialog) },
        )
    }
}

private fun NutriPortionPresetKind.toManualPresetKind(): CustomPortionPresetKind = when (this) {
    NutriPortionPresetKind.PIECE -> CustomPortionPresetKind.PIECE
    NutriPortionPresetKind.SMALL -> CustomPortionPresetKind.SMALL
    NutriPortionPresetKind.LARGE -> CustomPortionPresetKind.LARGE
    NutriPortionPresetKind.PACKAGE -> CustomPortionPresetKind.PACKAGE
}
