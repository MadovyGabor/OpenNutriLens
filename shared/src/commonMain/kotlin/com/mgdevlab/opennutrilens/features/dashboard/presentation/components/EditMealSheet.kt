package com.mgdevlab.opennutrilens.features.dashboard.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.features.ailogger.presentation.components.MealPhotoImage
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.dashboard.presentation.EditMealDraft
import com.mgdevlab.opennutrilens.features.dashboard.presentation.EditMealValidationError
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.edit_meal_delete
import com.mgdevlab.opennutrilens.resources.edit_meal_error_grams
import com.mgdevlab.opennutrilens.resources.edit_meal_error_macros
import com.mgdevlab.opennutrilens.resources.edit_meal_manual_override_toggle
import com.mgdevlab.opennutrilens.resources.edit_meal_portion_label
import com.mgdevlab.opennutrilens.resources.edit_meal_save
import com.mgdevlab.opennutrilens.resources.edit_meal_save_as_template
import com.mgdevlab.opennutrilens.resources.edit_meal_scaled_preview
import com.mgdevlab.opennutrilens.resources.edit_meal_slot_label
import com.mgdevlab.opennutrilens.resources.edit_meal_title
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import org.jetbrains.compose.resources.stringResource

/**
 * Modal bottom sheet for editing an existing meal: proportional gram scaling,
 * expandable manual macro override (Hick's Law), moving to another meal slot, and deletion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMealSheet(
    draft: EditMealDraft,
    onDismiss: () -> Unit,
    onUpdateGrams: (String) -> Unit,
    onToggleManualOverride: () -> Unit,
    onUpdateCalories: (String) -> Unit,
    onUpdateProtein: (String) -> Unit,
    onUpdateCarbs: (String) -> Unit,
    onUpdateFat: (String) -> Unit,
    onSelectSlot: (MealSlot) -> Unit,
    onSave: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    onDelete: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.section, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(Res.string.edit_meal_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = draft.originalMeal.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val photoUri = draft.originalMeal.photoUri
            if (!photoUri.isNullOrBlank()) {
                MealPhotoImage(
                    relativePath = photoUri,
                    contentDescription = draft.originalMeal.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
            }

            // Move to another meal slot (2x2 grid for generous 48dp touch targets)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = stringResource(Res.string.edit_meal_slot_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val slots = ObserveDashboardUseCase.FIXED_SLOT_ORDER
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    slots.chunked(2).forEach { rowSlots ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            rowSlots.forEach { slot ->
                                SlotChoiceChip(
                                    slot = slot,
                                    isSelected = draft.selectedSlot == slot,
                                    onClick = { onSelectSlot(slot) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Proportional gram scaling field
            NutriNumberField(
                value = draft.gramsInput,
                onValueChange = onUpdateGrams,
                label = stringResource(Res.string.edit_meal_portion_label),
                unitSuffix = gramsUnit,
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
                errorMessage = if (draft.validationError == EditMealValidationError.INVALID_GRAMS) {
                    stringResource(Res.string.edit_meal_error_grams)
                } else {
                    null
                },
            )

            // Live scaled macro summary preview
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = stringResource(Res.string.edit_meal_scaled_preview),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NutriMacroSummaryRow(
                    caloriesLabel = stringResource(Res.string.macro_kcal),
                    caloriesValue = "${draft.caloriesInput.ifBlank { "0" }} $kcalUnit",
                    proteinLabel = stringResource(Res.string.macro_protein),
                    proteinValue = "${draft.proteinInput.ifBlank { "0" }} $gramsUnit",
                    carbsLabel = stringResource(Res.string.macro_carbs),
                    carbsValue = "${draft.carbsInput.ifBlank { "0" }} $gramsUnit",
                    fatLabel = stringResource(Res.string.macro_fat),
                    fatValue = "${draft.fatInput.ifBlank { "0" }} $gramsUnit",
                )
            }

            // Expandable Manual Macro Override (Hick's Law progressive disclosure)
            Surface(
                onClick = onToggleManualOverride,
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.edit_meal_manual_override_toggle),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = if (draft.isManualOverrideExpanded) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = draft.isManualOverrideExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    if (draft.validationError == EditMealValidationError.INVALID_MACROS) {
                        Text(
                            text = stringResource(Res.string.edit_meal_error_macros),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        NutriNumberField(
                            value = draft.caloriesInput,
                            onValueChange = onUpdateCalories,
                            label = stringResource(Res.string.macro_kcal),
                            unitSuffix = kcalUnit,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        NutriNumberField(
                            value = draft.proteinInput,
                            onValueChange = onUpdateProtein,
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
                            value = draft.carbsInput,
                            onValueChange = onUpdateCarbs,
                            label = stringResource(Res.string.macro_carbs),
                            unitSuffix = gramsUnit,
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        NutriNumberField(
                            value = draft.fatInput,
                            onValueChange = onUpdateFat,
                            label = stringResource(Res.string.macro_fat),
                            unitSuffix = gramsUnit,
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Primary Save + Destructive Delete actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NutriPrimaryButton(
                    text = stringResource(Res.string.edit_meal_save),
                    onClick = onSave,
                    isLoading = draft.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
                NutriSecondaryButton(
                    text = stringResource(Res.string.edit_meal_save_as_template),
                    onClick = onSaveAsTemplate,
                    enabled = !draft.isSaving && !draft.originalMeal.isReadOnly,
                    leadingIcon = Icons.Rounded.BookmarkAdd,
                    modifier = Modifier.fillMaxWidth(),
                )
                NutriTextAction(
                    text = stringResource(Res.string.edit_meal_delete),
                    onClick = onDelete,
                    enabled = !draft.isSaving && !draft.originalMeal.isReadOnly,
                    leadingIcon = Icons.Rounded.Delete,
                    contentColor = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(spacing.sm))
        }
    }
}

@Composable
private fun SlotChoiceChip(
    slot: MealSlot,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier
            .defaultMinSize(minHeight = spacing.touchTargetMin)
            .semantics {
                selected = isSelected
                role = Role.RadioButton
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Icon(
                imageVector = mealSlotIcon(slot),
                contentDescription = null,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = mealSlotTitle(slot),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
