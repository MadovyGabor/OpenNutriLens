package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualIngredientDialogDraft
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualIngredientDialogError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.TemplateComposerIngredient
import com.mgdevlab.opennutrilens.features.meallogger.presentation.TemplateComposerState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.TemplateComposerValidationError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotChipRow
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
import com.mgdevlab.opennutrilens.resources.edit_meal_portion_label
import com.mgdevlab.opennutrilens.resources.logger_composer_default_slot_label
import com.mgdevlab.opennutrilens.resources.logger_composer_empty_ingredients
import com.mgdevlab.opennutrilens.resources.logger_composer_error_ingredients
import com.mgdevlab.opennutrilens.resources.logger_composer_error_name
import com.mgdevlab.opennutrilens.resources.logger_composer_ingredients_label
import com.mgdevlab.opennutrilens.resources.logger_composer_manual_btn
import com.mgdevlab.opennutrilens.resources.logger_composer_manual_dialog_add
import com.mgdevlab.opennutrilens.resources.logger_composer_manual_dialog_error_name
import com.mgdevlab.opennutrilens.resources.logger_composer_manual_dialog_error_values
import com.mgdevlab.opennutrilens.resources.logger_composer_manual_dialog_title
import com.mgdevlab.opennutrilens.resources.logger_composer_name_label
import com.mgdevlab.opennutrilens.resources.logger_composer_name_placeholder
import com.mgdevlab.opennutrilens.resources.logger_composer_pick_search_btn
import com.mgdevlab.opennutrilens.resources.logger_composer_save_cta
import com.mgdevlab.opennutrilens.resources.logger_composer_title
import com.mgdevlab.opennutrilens.resources.logger_manual_auto_kcal_hint
import com.mgdevlab.opennutrilens.resources.logger_manual_ingredient_name_label
import com.mgdevlab.opennutrilens.resources.logger_manual_ingredient_remove_cd
import com.mgdevlab.opennutrilens.resources.logger_search_add_cta
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen composite recipe/template builder supporting picking ingredients via
 * `FoodSearch -> FoodDetail (pickerMode = true)` as well as adding custom manual ingredients.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateComposerScreen(
    composerState: TemplateComposerState,
    onIntent: (MealLoggerIntent) -> Unit,
    onPickFromSearch: () -> Unit,
    onBack: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    val totalGrams = composerState.ingredients.sumOf { it.grams }
    val totalCalories = composerState.ingredients.sumOf { it.caloriesKcal }
    val totalProtein = composerState.ingredients.sumOf { it.proteinG }
    val totalCarbs = composerState.ingredients.sumOf { it.carbsG }
    val totalFat = composerState.ingredients.sumOf { it.fatG }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(Res.string.logger_composer_title),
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
                        text = stringResource(Res.string.logger_composer_save_cta),
                        onClick = { onIntent(MealLoggerIntent.SubmitTemplateComposer) },
                        isLoading = composerState.isSaving,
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
            val isNameError = composerState.validationError == TemplateComposerValidationError.NAME_REQUIRED
            OutlinedTextField(
                value = composerState.name,
                onValueChange = { onIntent(MealLoggerIntent.UpdateComposerName(it)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                label = { Text(text = stringResource(Res.string.logger_composer_name_label)) },
                placeholder = { Text(text = stringResource(Res.string.logger_composer_name_placeholder)) },
                isError = isNameError,
                supportingText = if (isNameError) {
                    {
                        Text(
                            text = stringResource(Res.string.logger_composer_error_name),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    null
                },
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = stringResource(Res.string.logger_composer_default_slot_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                MealSlotChipRow(
                    selectedSlot = composerState.defaultSlot,
                    onSelectSlot = { onIntent(MealLoggerIntent.SelectComposerSlot(it)) },
                )
            }

            // Live totals Hero Card
            NutriHeroCard {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Text(
                        text = stringResource(Res.string.dashboard_meal_grams, totalGrams.roundToInt()),
                        style = MaterialTheme.typography.labelLarge.withTabularFigures(),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    NutriMacroSummaryRow(
                        caloriesLabel = stringResource(Res.string.macro_kcal),
                        caloriesValue = "${totalCalories.roundToInt()} $kcalUnit",
                        proteinLabel = stringResource(Res.string.macro_protein),
                        proteinValue = "${totalProtein.roundToInt()} $gramsUnit",
                        carbsLabel = stringResource(Res.string.macro_carbs),
                        carbsValue = "${totalCarbs.roundToInt()} $gramsUnit",
                        fatLabel = stringResource(Res.string.macro_fat),
                        fatValue = "${totalFat.roundToInt()} $gramsUnit",
                    )
                }
            }

            // Ingredients header + actions
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Text(
                    text = stringResource(Res.string.logger_composer_ingredients_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NutriSecondaryButton(
                        text = stringResource(Res.string.logger_composer_pick_search_btn),
                        onClick = onPickFromSearch,
                        leadingIcon = Icons.Rounded.Search,
                        modifier = Modifier.weight(1f),
                    )
                    NutriTextAction(
                        text = stringResource(Res.string.logger_composer_manual_btn),
                        onClick = { onIntent(MealLoggerIntent.OpenComposerManualIngredient) },
                        leadingIcon = Icons.Rounded.Add,
                    )
                }

                if (composerState.validationError == TemplateComposerValidationError.INGREDIENTS_REQUIRED) {
                    Text(
                        text = stringResource(Res.string.logger_composer_error_ingredients),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (composerState.ingredients.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(Res.string.logger_composer_empty_ingredients),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(spacing.lg),
                        )
                    }
                } else {
                    composerState.ingredients.forEach { ingredient ->
                        ComposerIngredientCard(
                            ingredient = ingredient,
                            onRemove = { onIntent(MealLoggerIntent.RemoveComposerIngredient(ingredient.id)) },
                        )
                    }
                }
            }
        }
    }

    val dialogDraft = composerState.manualIngredientDraft
    if (dialogDraft != null) {
        ManualIngredientDialog(
            draft = dialogDraft,
            onIntent = onIntent,
        )
    }
}

@Composable
private fun ComposerIngredientCard(
    ingredient: TemplateComposerIngredient,
    onRemove: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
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
                .padding(start = spacing.lg, top = spacing.md, bottom = spacing.md, end = spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Text(
                        text = stringResource(Res.string.dashboard_meal_grams, ingredient.grams.roundToInt()),
                        style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(Res.string.dashboard_meal_kcal, ingredient.caloriesKcal.roundToInt()),
                        style = MaterialTheme.typography.bodySmall.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            Res.string.dashboard_meal_macros_compact,
                            ingredient.proteinG.roundToInt(),
                            ingredient.carbsG.roundToInt(),
                            ingredient.fatG.roundToInt(),
                        ),
                        style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(spacing.touchTargetMin),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(Res.string.logger_manual_ingredient_remove_cd),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ManualIngredientDialog(
    draft: ManualIngredientDialogDraft,
    onIntent: (MealLoggerIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    AlertDialog(
        onDismissRequest = { onIntent(MealLoggerIntent.DismissComposerManualIngredient) },
        title = { Text(text = stringResource(Res.string.logger_composer_manual_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                OutlinedTextField(
                    value = draft.name,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientName(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    label = { Text(text = stringResource(Res.string.logger_manual_ingredient_name_label)) },
                    isError = draft.validationError == ManualIngredientDialogError.NAME_REQUIRED,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    NutriNumberField(
                        value = draft.gramsInput,
                        onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientGrams(it)) },
                        label = stringResource(Res.string.edit_meal_portion_label),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    NutriNumberField(
                        value = draft.caloriesInput,
                        onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientCalories(it)) },
                        label = stringResource(Res.string.macro_kcal),
                        unitSuffix = kcalUnit,
                        supportingText = if (!draft.isCaloriesManuallyEdited) {
                            stringResource(Res.string.logger_manual_auto_kcal_hint)
                        } else {
                            null
                        },
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    NutriNumberField(
                        value = draft.proteinInput,
                        onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientProtein(it)) },
                        label = stringResource(Res.string.macro_protein),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    NutriNumberField(
                        value = draft.carbsInput,
                        onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientCarbs(it)) },
                        label = stringResource(Res.string.macro_carbs),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    NutriNumberField(
                        value = draft.fatInput,
                        onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientFat(it)) },
                        label = stringResource(Res.string.macro_fat),
                        unitSuffix = gramsUnit,
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                        modifier = Modifier.weight(1f),
                    )
                }

                val errorRes = when (draft.validationError) {
                    ManualIngredientDialogError.NAME_REQUIRED -> Res.string.logger_composer_manual_dialog_error_name
                    ManualIngredientDialogError.INVALID_VALUES -> Res.string.logger_composer_manual_dialog_error_values
                    null -> null
                }
                if (errorRes != null) {
                    Text(
                        text = stringResource(errorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onIntent(MealLoggerIntent.ConfirmComposerManualIngredient) }) {
                Text(text = stringResource(Res.string.logger_composer_manual_dialog_add))
            }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(MealLoggerIntent.DismissComposerManualIngredient) }) {
                Text(text = stringResource(Res.string.date_picker_cancel))
            }
        },
    )
}
