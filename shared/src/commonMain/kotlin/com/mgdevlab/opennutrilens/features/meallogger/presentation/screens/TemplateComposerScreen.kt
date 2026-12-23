package com.mgdevlab.opennutrilens.features.meallogger.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriInlineNumberPill
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroStrip
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTonalTextField
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualIngredientDialogDraft
import com.mgdevlab.opennutrilens.features.meallogger.presentation.ManualIngredientDialogError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerIntent
import com.mgdevlab.opennutrilens.features.meallogger.presentation.TemplateComposerIngredient
import com.mgdevlab.opennutrilens.features.meallogger.presentation.TemplateComposerState
import com.mgdevlab.opennutrilens.features.meallogger.presentation.TemplateComposerValidationError
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.MealSlotDropdown
import com.mgdevlab.opennutrilens.features.meallogger.presentation.components.NutritionLabelMacroCard
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.dashboard_meal_grams
import com.mgdevlab.opennutrilens.resources.dashboard_meal_kcal
import com.mgdevlab.opennutrilens.resources.dashboard_meal_macros_compact
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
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
import com.mgdevlab.opennutrilens.resources.logger_detail_amount_label
import com.mgdevlab.opennutrilens.resources.logger_manual_badge_auto
import com.mgdevlab.opennutrilens.resources.logger_manual_ingredient_name_label
import com.mgdevlab.opennutrilens.resources.logger_manual_ingredient_remove_cd
import com.mgdevlab.opennutrilens.resources.macro_calories_title
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

/**
 * Full-screen composite recipe/template builder using *Terracotta & Sage* shared components:
 * sleek TopAppBar meal-slot dropdown, calm [NutriMacroStrip] live totals, balanced action row,
 * and aligned `ManualIngredientDialog`.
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
                actions = {
                    MealSlotDropdown(
                        selectedSlot = composerState.defaultSlot,
                        onSelectSlot = { onIntent(MealLoggerIntent.SelectComposerSlot(it)) },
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
                    text = stringResource(Res.string.logger_composer_save_cta),
                    onClick = { onIntent(MealLoggerIntent.SubmitTemplateComposer) },
                    isLoading = composerState.isSaving,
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
            // 1. Template Name
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                NutriSectionHeader(title = stringResource(Res.string.logger_composer_name_label))
                NutriTonalTextField(
                    value = composerState.name,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateComposerName(it)) },
                    placeholder = stringResource(Res.string.logger_composer_name_placeholder),
                    isError = composerState.validationError == TemplateComposerValidationError.NAME_REQUIRED,
                    errorText = stringResource(Res.string.logger_composer_error_name),
                    imeAction = ImeAction.Done,
                )
            }

            // 2. Live totals (calm flat macro strip — zero nested cards, zero truncation)
            NutriSectionCard(shape = MaterialTheme.shapes.large) {
                NutriMacroStrip(
                    caloriesValue = totalCalories.roundToInt().toString(),
                    caloriesUnit = kcalUnit,
                    proteinLabel = stringResource(Res.string.macro_protein_title),
                    proteinValue = "${totalProtein.roundToInt()} $gramsUnit",
                    carbsLabel = stringResource(Res.string.macro_carbs_title),
                    carbsValue = "${totalCarbs.roundToInt()} $gramsUnit",
                    fatLabel = stringResource(Res.string.macro_fat_title),
                    fatValue = "${totalFat.roundToInt()} $gramsUnit",
                    trailingBadge = stringResource(Res.string.dashboard_meal_grams, totalGrams.roundToInt()),
                )
            }

            // 3. Ingredients header + balanced actions + list
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.logger_composer_ingredients_label))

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
                    Surface(
                        onClick = { onIntent(MealLoggerIntent.OpenComposerManualIngredient) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.heightIn(min = spacing.buttonHeight),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(Res.string.logger_composer_manual_btn),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }

                if (composerState.validationError == TemplateComposerValidationError.INGREDIENTS_REQUIRED) {
                    Text(
                        text = stringResource(Res.string.logger_composer_error_ingredients),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (composerState.ingredients.isEmpty()) {
                    NutriSectionCard(shape = MaterialTheme.shapes.medium) {
                        Text(
                            text = stringResource(Res.string.logger_composer_empty_ingredients),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    NutriSectionCard(
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            composerState.ingredients.forEachIndexed { index, ingredient ->
                                ComposerIngredientRow(
                                    ingredient = ingredient,
                                    onRemove = {
                                        onIntent(MealLoggerIntent.RemoveComposerIngredient(ingredient.id))
                                    },
                                )
                                if (index < composerState.ingredients.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.padding(horizontal = spacing.lg),
                                    )
                                }
                            }
                        }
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
private fun ComposerIngredientRow(
    ingredient: TemplateComposerIngredient,
    onRemove: () -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.touchTargetMin)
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

@Composable
private fun ManualIngredientDialog(
    draft: ManualIngredientDialogDraft,
    onIntent: (MealLoggerIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    val gramsUnit = stringResource(Res.string.unit_grams)
    val kcalUnit = stringResource(Res.string.unit_kcal)

    AlertDialog(
        onDismissRequest = { onIntent(MealLoggerIntent.DismissComposerManualIngredient) },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(text = stringResource(Res.string.logger_composer_manual_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                NutriTonalTextField(
                    value = draft.name,
                    onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientName(it)) },
                    placeholder = stringResource(Res.string.logger_manual_ingredient_name_label),
                    isError = draft.validationError == ManualIngredientDialogError.NAME_REQUIRED,
                    errorText = stringResource(Res.string.logger_composer_manual_dialog_error_name),
                    imeAction = ImeAction.Next,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.logger_detail_amount_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        NutriInlineNumberPill(
                            value = draft.gramsInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientGrams(it)) },
                            unitSuffix = gramsUnit,
                            imeAction = ImeAction.Next,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Text(
                                text = stringResource(Res.string.macro_calories_title),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!draft.isCaloriesManuallyEdited) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.logger_manual_badge_auto),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        NutriInlineNumberPill(
                            value = draft.caloriesInput,
                            onValueChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientCalories(it)) },
                            unitSuffix = kcalUnit,
                            valueColor = macroColors.calories,
                            imeAction = ImeAction.Next,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        )
                    }
                }

                NutritionLabelMacroCard(
                    proteinInput = draft.proteinInput,
                    carbsInput = draft.carbsInput,
                    fatInput = draft.fatInput,
                    onProteinChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientProtein(it)) },
                    onCarbsChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientCarbs(it)) },
                    onFatChange = { onIntent(MealLoggerIntent.UpdateComposerManualIngredientFat(it)) },
                    fatImeAction = ImeAction.Done,
                )

                if (draft.validationError == ManualIngredientDialogError.INVALID_VALUES) {
                    Text(
                        text = stringResource(Res.string.logger_composer_manual_dialog_error_values),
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
