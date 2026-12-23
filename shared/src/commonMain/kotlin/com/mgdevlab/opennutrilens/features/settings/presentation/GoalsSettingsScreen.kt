package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSelectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.onboarding.domain.MacroValueValidationError
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.settings.presentation.components.SettingsStatusPill
import com.mgdevlab.opennutrilens.features.settings.presentation.components.TargetComparisonSheet
import com.mgdevlab.opennutrilens.features.settings.presentation.components.TargetDiffItem
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.dialog_ok
import com.mgdevlab.opennutrilens.resources.macro_calories_title
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.macro_water
import com.mgdevlab.opennutrilens.resources.macro_water_title
import com.mgdevlab.opennutrilens.resources.onboarding_goal_gain_badge
import com.mgdevlab.opennutrilens.resources.onboarding_goal_gain_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_gain_title
import com.mgdevlab.opennutrilens.resources.onboarding_goal_lose_badge
import com.mgdevlab.opennutrilens.resources.onboarding_goal_lose_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_lose_title
import com.mgdevlab.opennutrilens.resources.onboarding_goal_maintain_badge
import com.mgdevlab.opennutrilens.resources.onboarding_goal_maintain_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_maintain_title
import com.mgdevlab.opennutrilens.resources.onboarding_goal_recomp_badge
import com.mgdevlab.opennutrilens.resources.onboarding_goal_recomp_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_recomp_title
import com.mgdevlab.opennutrilens.resources.onboarding_plan_creatine_toggle
import com.mgdevlab.opennutrilens.resources.settings_error_invalid_number
import com.mgdevlab.opennutrilens.resources.settings_error_must_be_positive
import com.mgdevlab.opennutrilens.resources.settings_error_save_failed
import com.mgdevlab.opennutrilens.resources.settings_goals_active_plan_title
import com.mgdevlab.opennutrilens.resources.settings_goals_applies_today_note
import com.mgdevlab.opennutrilens.resources.settings_goals_bmr_short
import com.mgdevlab.opennutrilens.resources.settings_goals_confirm_title
import com.mgdevlab.opennutrilens.resources.settings_goals_custom_badge
import com.mgdevlab.opennutrilens.resources.settings_goals_energy_info_body
import com.mgdevlab.opennutrilens.resources.settings_goals_energy_info_title
import com.mgdevlab.opennutrilens.resources.settings_goals_plan_section
import com.mgdevlab.opennutrilens.resources.settings_goals_reset_recommended
import com.mgdevlab.opennutrilens.resources.settings_goals_save
import com.mgdevlab.opennutrilens.resources.settings_goals_saved
import com.mgdevlab.opennutrilens.resources.settings_goals_targets_section
import com.mgdevlab.opennutrilens.resources.settings_goals_tdee_short
import com.mgdevlab.opennutrilens.resources.settings_goals_title
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import com.mgdevlab.opennutrilens.resources.unit_ml
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Koin-wired entry point for the Goals & Plan Settings sub-screen.
 */
@Composable
fun GoalsSettingsRouteScreen(
    onBack: () -> Unit,
    viewModel: GoalsSettingsViewModel = koinViewModel(),
    snackbarController: SnackbarController = koinInject(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                GoalsSettingsEffect.Saved -> {
                    snackbarController.showSnackbar(
                        SnackbarEvent(
                            message = UiText.StringRes(Res.string.settings_goals_saved),
                            kind = SnackbarKind.SUCCESS,
                        ),
                    )
                    onBack()
                }
                GoalsSettingsEffect.SaveFailed -> {
                    snackbarController.showSnackbar(
                        SnackbarEvent(
                            message = UiText.StringRes(Res.string.settings_error_save_failed),
                            kind = SnackbarKind.ERROR,
                        ),
                    )
                }
            }
        }
    }

    GoalsSettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

/**
 * Stateless Goals & Plan screen pairing a live summary card (Cal AI pattern) with human-readable
 * energy burn labels + info dialog, all 4 plan selection cards, color-coded manual overrides,
 * and a before -> after save confirmation dialog.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsSettingsScreen(
    state: GoalsSettingsState,
    onIntent: (GoalsSettingsIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val macroColors = OpenNutriLensTheme.macroColors
    var showEnergyInfoDialog by remember { mutableStateOf(false) }

    val planBadge = when (state.selectedGoalType) {
        NutritionGoalType.LOSE_WEIGHT -> stringResource(Res.string.onboarding_goal_lose_badge)
        NutritionGoalType.BODY_RECOMP -> stringResource(Res.string.onboarding_goal_recomp_badge)
        NutritionGoalType.MAINTAIN -> stringResource(Res.string.onboarding_goal_maintain_badge)
        NutritionGoalType.GAIN_MUSCLE -> stringResource(Res.string.onboarding_goal_gain_badge)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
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
                title = {
                    Text(
                        text = stringResource(Res.string.settings_goals_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
        bottomBar = {
            NutriBottomActionBar {
                NutriPrimaryButton(
                    text = stringResource(Res.string.settings_goals_save),
                    onClick = { onIntent(GoalsSettingsIntent.RequestSave) },
                    enabled = !state.isLoading && !state.isSaving,
                    isLoading = state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // Live summary hero card
            NutriHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.settings_goals_active_plan_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SettingsStatusPill(
                        text = if (state.isCustomOverride) {
                            stringResource(Res.string.settings_goals_custom_badge)
                        } else {
                            planBadge
                        },
                        containerColor = if (state.isCustomOverride) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (state.isCustomOverride) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    )
                }

                NutriMacroSummaryRow(
                    caloriesLabel = stringResource(Res.string.macro_kcal),
                    caloriesValue = "${state.displayCalories} ${stringResource(Res.string.unit_kcal)}",
                    proteinLabel = stringResource(Res.string.macro_protein),
                    proteinValue = "${state.displayProtein} ${stringResource(Res.string.unit_grams)}",
                    carbsLabel = stringResource(Res.string.macro_carbs),
                    carbsValue = "${state.displayCarbs} ${stringResource(Res.string.unit_grams)}",
                    fatLabel = stringResource(Res.string.macro_fat),
                    fatValue = "${state.displayFat} ${stringResource(Res.string.unit_grams)}",
                    waterLabel = stringResource(Res.string.macro_water),
                    waterValue = "${state.displayWater} ${stringResource(Res.string.unit_ml)}",
                )

                val plan = state.recommendedPlan
                if (plan != null) {
                    val kcalUnit = stringResource(Res.string.unit_kcal)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            EnergyMetricChip(
                                label = stringResource(Res.string.settings_goals_bmr_short),
                                value = "${plan.bmrKcal} $kcalUnit",
                            )
                            EnergyMetricChip(
                                label = stringResource(Res.string.settings_goals_tdee_short),
                                value = "${plan.tdeeKcal} $kcalUnit",
                            )
                        }
                        IconButton(
                            onClick = { showEnergyInfoDialog = true },
                            modifier = Modifier.size(spacing.touchTargetMin),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = stringResource(Res.string.settings_goals_energy_info_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // 4 Plan selection cards
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.settings_goals_plan_section))
                NutriSelectionCard(
                    title = stringResource(Res.string.onboarding_goal_lose_title),
                    subtitle = stringResource(Res.string.onboarding_goal_lose_subtitle),
                    badge = stringResource(Res.string.onboarding_goal_lose_badge),
                    leadingIcon = Icons.Rounded.TrendingDown,
                    selected = state.selectedGoalType == NutritionGoalType.LOSE_WEIGHT,
                    onClick = { onIntent(GoalsSettingsIntent.SelectPlan(NutritionGoalType.LOSE_WEIGHT)) },
                )
                NutriSelectionCard(
                    title = stringResource(Res.string.onboarding_goal_recomp_title),
                    subtitle = stringResource(Res.string.onboarding_goal_recomp_subtitle),
                    badge = stringResource(Res.string.onboarding_goal_recomp_badge),
                    leadingIcon = Icons.Rounded.Bolt,
                    selected = state.selectedGoalType == NutritionGoalType.BODY_RECOMP,
                    onClick = { onIntent(GoalsSettingsIntent.SelectPlan(NutritionGoalType.BODY_RECOMP)) },
                )
                NutriSelectionCard(
                    title = stringResource(Res.string.onboarding_goal_maintain_title),
                    subtitle = stringResource(Res.string.onboarding_goal_maintain_subtitle),
                    badge = stringResource(Res.string.onboarding_goal_maintain_badge),
                    leadingIcon = Icons.Rounded.Balance,
                    selected = state.selectedGoalType == NutritionGoalType.MAINTAIN,
                    onClick = { onIntent(GoalsSettingsIntent.SelectPlan(NutritionGoalType.MAINTAIN)) },
                )
                NutriSelectionCard(
                    title = stringResource(Res.string.onboarding_goal_gain_title),
                    subtitle = stringResource(Res.string.onboarding_goal_gain_subtitle),
                    badge = stringResource(Res.string.onboarding_goal_gain_badge),
                    leadingIcon = Icons.Rounded.FitnessCenter,
                    selected = state.selectedGoalType == NutritionGoalType.GAIN_MUSCLE,
                    onClick = { onIntent(GoalsSettingsIntent.SelectPlan(NutritionGoalType.GAIN_MUSCLE)) },
                )
                AnimatedVisibility(visible = state.supportsCreatineToggle) {
                    NutriSectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            Text(
                                text = stringResource(Res.string.onboarding_plan_creatine_toggle),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = state.isTakingCreatine,
                                onCheckedChange = { onIntent(GoalsSettingsIntent.ToggleCreatine) },
                            )
                        }
                    }
                }
            }

            // Manual macro & water overrides (Cal AI pattern)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.settings_goals_targets_section))
                NutriSectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        MacroTargetEditorRow(
                            dotColor = macroColors.calories,
                            value = state.caloriesInput,
                            onValueChange = { onIntent(GoalsSettingsIntent.UpdateCalories(it)) },
                            label = stringResource(Res.string.macro_calories_title),
                            unit = stringResource(Res.string.unit_kcal),
                            errorMessage = state.caloriesError?.toLocalizedMessage(),
                        )
                        MacroTargetEditorRow(
                            dotColor = macroColors.protein,
                            value = state.proteinInput,
                            onValueChange = { onIntent(GoalsSettingsIntent.UpdateProtein(it)) },
                            label = stringResource(Res.string.macro_protein_title),
                            unit = stringResource(Res.string.unit_grams),
                            errorMessage = state.proteinError?.toLocalizedMessage(),
                        )
                        MacroTargetEditorRow(
                            dotColor = macroColors.carbs,
                            value = state.carbsInput,
                            onValueChange = { onIntent(GoalsSettingsIntent.UpdateCarbs(it)) },
                            label = stringResource(Res.string.macro_carbs_title),
                            unit = stringResource(Res.string.unit_grams),
                            errorMessage = state.carbsError?.toLocalizedMessage(),
                        )
                        MacroTargetEditorRow(
                            dotColor = macroColors.fat,
                            value = state.fatInput,
                            onValueChange = { onIntent(GoalsSettingsIntent.UpdateFat(it)) },
                            label = stringResource(Res.string.macro_fat_title),
                            unit = stringResource(Res.string.unit_grams),
                            errorMessage = state.fatError?.toLocalizedMessage(),
                        )
                        MacroTargetEditorRow(
                            dotColor = MaterialTheme.colorScheme.secondary,
                            value = state.waterInput,
                            onValueChange = { onIntent(GoalsSettingsIntent.UpdateWater(it)) },
                            label = stringResource(Res.string.macro_water),
                            unit = stringResource(Res.string.unit_ml),
                            errorMessage = state.waterError?.toLocalizedMessage(),
                            imeAction = ImeAction.Done,
                        )

                        NutriTextAction(
                            text = stringResource(Res.string.settings_goals_reset_recommended),
                            onClick = { onIntent(GoalsSettingsIntent.ResetToRecommended) },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                }
            }
        }
    }

    if (showEnergyInfoDialog) {
        AlertDialog(
            onDismissRequest = { showEnergyInfoDialog = false },
            title = {
                Text(text = stringResource(Res.string.settings_goals_energy_info_title))
            },
            text = {
                Text(
                    text = stringResource(Res.string.settings_goals_energy_info_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showEnergyInfoDialog = false }) {
                    Text(text = stringResource(Res.string.dialog_ok))
                }
            },
        )
    }

    val pending = state.pendingValidatedGoals
    if (state.showSaveConfirmation && pending != null) {
        val initial = state.initialGoals
        val kcalUnit = stringResource(Res.string.unit_kcal)
        val gramsUnit = stringResource(Res.string.unit_grams)
        val mlUnit = stringResource(Res.string.unit_ml)

        TargetComparisonSheet(
            title = stringResource(Res.string.settings_goals_confirm_title),
            appliesTodayNote = stringResource(Res.string.settings_goals_applies_today_note),
            items = listOf(
                TargetDiffItem(
                    label = stringResource(Res.string.macro_calories_title),
                    dotColor = macroColors.calories,
                    oldValue = initial?.caloriesKcal,
                    newValue = pending.caloriesKcal,
                    unit = kcalUnit,
                ),
                TargetDiffItem(
                    label = stringResource(Res.string.macro_protein_title),
                    dotColor = macroColors.protein,
                    oldValue = initial?.proteinG,
                    newValue = pending.proteinG,
                    unit = gramsUnit,
                ),
                TargetDiffItem(
                    label = stringResource(Res.string.macro_carbs_title),
                    dotColor = macroColors.carbs,
                    oldValue = initial?.carbsG,
                    newValue = pending.carbsG,
                    unit = gramsUnit,
                ),
                TargetDiffItem(
                    label = stringResource(Res.string.macro_fat_title),
                    dotColor = macroColors.fat,
                    oldValue = initial?.fatG,
                    newValue = pending.fatG,
                    unit = gramsUnit,
                ),
                TargetDiffItem(
                    label = stringResource(Res.string.macro_water_title),
                    dotColor = MaterialTheme.colorScheme.secondary,
                    oldValue = initial?.waterGoalMl,
                    newValue = pending.waterGoalMl ?: state.displayWater,
                    unit = mlUnit,
                ),
            ),
            primaryActionLabel = stringResource(Res.string.settings_goals_save),
            onPrimaryAction = { onIntent(GoalsSettingsIntent.ConfirmSave) },
            onDismiss = { onIntent(GoalsSettingsIntent.DismissSaveConfirmation) },
        )
    }
}

@Composable
private fun EnergyMetricChip(
    label: String,
    value: String,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.withTabularFigures(),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun MacroTargetEditorRow(
    dotColor: Color,
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    errorMessage: String?,
    imeAction: ImeAction = ImeAction.Next,
) {
    val spacing = OpenNutriLensTheme.spacing
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color = dotColor, shape = CircleShape),
        )
        NutriNumberField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            unitSuffix = unit,
            errorMessage = errorMessage,
            imeAction = imeAction,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MacroValueValidationError.toLocalizedMessage(): String = when (this) {
    MacroValueValidationError.INVALID_FORMAT -> stringResource(Res.string.settings_error_invalid_number)
    MacroValueValidationError.MUST_BE_POSITIVE -> stringResource(Res.string.settings_error_must_be_positive)
}
