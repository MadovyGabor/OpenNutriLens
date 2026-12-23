package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriBottomActionBar
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSectionHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSelectionCard
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.presentation.components.TactileRulerPicker
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.date_picker_cancel
import com.mgdevlab.opennutrilens.resources.macro_calories_title
import com.mgdevlab.opennutrilens.resources.macro_carbs_title
import com.mgdevlab.opennutrilens.resources.macro_fat_title
import com.mgdevlab.opennutrilens.resources.macro_protein_title
import com.mgdevlab.opennutrilens.resources.macro_water
import com.mgdevlab.opennutrilens.resources.onboarding_activity_extra_steps
import com.mgdevlab.opennutrilens.resources.onboarding_activity_extra_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_extra_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_light_steps
import com.mgdevlab.opennutrilens.resources.onboarding_activity_light_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_light_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_moderate_steps
import com.mgdevlab.opennutrilens.resources.onboarding_activity_moderate_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_moderate_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_sedentary_steps
import com.mgdevlab.opennutrilens.resources.onboarding_activity_sedentary_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_sedentary_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_steps
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_title
import com.mgdevlab.opennutrilens.resources.onboarding_sex_female
import com.mgdevlab.opennutrilens.resources.onboarding_sex_male
import com.mgdevlab.opennutrilens.resources.settings_error_save_failed
import com.mgdevlab.opennutrilens.resources.settings_profile_activity_section
import com.mgdevlab.opennutrilens.resources.settings_profile_confirm_profile_only_action
import com.mgdevlab.opennutrilens.resources.settings_profile_confirm_recalc_action
import com.mgdevlab.opennutrilens.resources.settings_profile_confirm_title
import com.mgdevlab.opennutrilens.resources.settings_profile_custom_override_note
import com.mgdevlab.opennutrilens.resources.settings_profile_metric_age
import com.mgdevlab.opennutrilens.resources.settings_profile_metric_height
import com.mgdevlab.opennutrilens.resources.settings_profile_metric_weight
import com.mgdevlab.opennutrilens.resources.settings_profile_metrics_section
import com.mgdevlab.opennutrilens.resources.settings_profile_recalc_history_note
import com.mgdevlab.opennutrilens.resources.settings_profile_save
import com.mgdevlab.opennutrilens.resources.settings_profile_save_recalc
import com.mgdevlab.opennutrilens.resources.settings_profile_saved
import com.mgdevlab.opennutrilens.resources.settings_profile_sex_section
import com.mgdevlab.opennutrilens.resources.settings_profile_sheet_done
import com.mgdevlab.opennutrilens.resources.settings_profile_title
import com.mgdevlab.opennutrilens.resources.unit_cm
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import com.mgdevlab.opennutrilens.resources.unit_kg
import com.mgdevlab.opennutrilens.resources.unit_ml
import com.mgdevlab.opennutrilens.resources.unit_years
import com.mgdevlab.opennutrilens.resources.unit_years_short
import kotlin.math.abs
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Koin-wired entry point for the Profile & Body Metrics Settings sub-screen.
 */
@Composable
fun ProfileSettingsRouteScreen(
    onBack: () -> Unit,
    viewModel: ProfileSettingsViewModel = koinViewModel(),
    snackbarController: SnackbarController = koinInject(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ProfileSettingsEffect.Saved -> {
                    snackbarController.showSnackbar(
                        SnackbarEvent(
                            message = UiText.StringRes(Res.string.settings_profile_saved),
                            kind = SnackbarKind.SUCCESS,
                        ),
                    )
                    onBack()
                }
                ProfileSettingsEffect.SaveFailed -> {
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

    ProfileSettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

/**
 * Stateless Profile & Body Metrics screen reusing onboarding's [TactileRulerPicker] inside
 * a focused `ModalBottomSheet` and confirming recalculation via a before -> after `AlertDialog`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    state: ProfileSettingsState,
    onIntent: (ProfileSettingsIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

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
                        text = stringResource(Res.string.settings_profile_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
        bottomBar = {
            NutriBottomActionBar {
                NutriPrimaryButton(
                    text = stringResource(
                        if (state.hasChanges) {
                            Res.string.settings_profile_save_recalc
                        } else {
                            Res.string.settings_profile_save
                        },
                    ),
                    onClick = { onIntent(ProfileSettingsIntent.RequestSave) },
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
            // Biological Sex
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.settings_profile_sex_section))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    NutriSelectionCard(
                        title = stringResource(Res.string.onboarding_sex_male),
                        leadingIcon = Icons.Rounded.Male,
                        selected = state.biologicalSex == BiologicalSex.MALE,
                        compact = true,
                        onClick = { onIntent(ProfileSettingsIntent.SelectSex(BiologicalSex.MALE)) },
                        modifier = Modifier.weight(1f),
                    )
                    NutriSelectionCard(
                        title = stringResource(Res.string.onboarding_sex_female),
                        leadingIcon = Icons.Rounded.Female,
                        selected = state.biologicalSex == BiologicalSex.FEMALE,
                        compact = true,
                        onClick = { onIntent(ProfileSettingsIntent.SelectSex(BiologicalSex.FEMALE)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Symmetrical 3-column body metric tiles -> TactileRulerPicker bottom sheet
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.settings_profile_metrics_section))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    MetricValueTile(
                        label = stringResource(Res.string.settings_profile_metric_age),
                        value = state.ageYears.toString(),
                        unit = stringResource(Res.string.unit_years_short),
                        onClick = { onIntent(ProfileSettingsIntent.OpenMetricSheet(ProfileMetricSheet.AGE)) },
                        modifier = Modifier.weight(1f),
                    )
                    MetricValueTile(
                        label = stringResource(Res.string.settings_profile_metric_height),
                        value = state.heightCm.roundToInt().toString(),
                        unit = stringResource(Res.string.unit_cm),
                        onClick = { onIntent(ProfileSettingsIntent.OpenMetricSheet(ProfileMetricSheet.HEIGHT)) },
                        modifier = Modifier.weight(1f),
                    )
                    MetricValueTile(
                        label = stringResource(Res.string.settings_profile_metric_weight),
                        value = formatWeight(state.weightKg),
                        unit = stringResource(Res.string.unit_kg),
                        onClick = { onIntent(ProfileSettingsIntent.OpenMetricSheet(ProfileMetricSheet.WEIGHT)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Activity level cards
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                NutriSectionHeader(title = stringResource(Res.string.settings_profile_activity_section))
                ActivityLevelOptionCard(
                    title = stringResource(Res.string.onboarding_activity_sedentary_title),
                    subtitle = stringResource(Res.string.onboarding_activity_sedentary_subtitle),
                    stepsBadge = stringResource(Res.string.onboarding_activity_sedentary_steps),
                    selected = state.activityLevel == ActivityLevel.SEDENTARY,
                    onClick = { onIntent(ProfileSettingsIntent.SelectActivityLevel(ActivityLevel.SEDENTARY)) },
                )
                ActivityLevelOptionCard(
                    title = stringResource(Res.string.onboarding_activity_light_title),
                    subtitle = stringResource(Res.string.onboarding_activity_light_subtitle),
                    stepsBadge = stringResource(Res.string.onboarding_activity_light_steps),
                    selected = state.activityLevel == ActivityLevel.LIGHTLY_ACTIVE,
                    onClick = { onIntent(ProfileSettingsIntent.SelectActivityLevel(ActivityLevel.LIGHTLY_ACTIVE)) },
                )
                ActivityLevelOptionCard(
                    title = stringResource(Res.string.onboarding_activity_moderate_title),
                    subtitle = stringResource(Res.string.onboarding_activity_moderate_subtitle),
                    stepsBadge = stringResource(Res.string.onboarding_activity_moderate_steps),
                    selected = state.activityLevel == ActivityLevel.MODERATELY_ACTIVE,
                    onClick = { onIntent(ProfileSettingsIntent.SelectActivityLevel(ActivityLevel.MODERATELY_ACTIVE)) },
                )
                ActivityLevelOptionCard(
                    title = stringResource(Res.string.onboarding_activity_very_title),
                    subtitle = stringResource(Res.string.onboarding_activity_very_subtitle),
                    stepsBadge = stringResource(Res.string.onboarding_activity_very_steps),
                    selected = state.activityLevel == ActivityLevel.VERY_ACTIVE,
                    onClick = { onIntent(ProfileSettingsIntent.SelectActivityLevel(ActivityLevel.VERY_ACTIVE)) },
                )
                ActivityLevelOptionCard(
                    title = stringResource(Res.string.onboarding_activity_extra_title),
                    subtitle = stringResource(Res.string.onboarding_activity_extra_subtitle),
                    stepsBadge = stringResource(Res.string.onboarding_activity_extra_steps),
                    selected = state.activityLevel == ActivityLevel.EXTRA_ACTIVE,
                    onClick = { onIntent(ProfileSettingsIntent.SelectActivityLevel(ActivityLevel.EXTRA_ACTIVE)) },
                )
            }
        }
    }

    if (state.showSaveConfirmation && state.previewPlan != null) {
        val preview = state.previewPlan
        val current = state.currentGoals
        val kcalUnit = stringResource(Res.string.unit_kcal)
        val gramsUnit = stringResource(Res.string.unit_grams)
        val mlUnit = stringResource(Res.string.unit_ml)

        AlertDialog(
            onDismissRequest = { onIntent(ProfileSettingsIntent.DismissSaveConfirmation) },
            title = {
                Text(text = stringResource(Res.string.settings_profile_confirm_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    TargetDiffRow(
                        label = stringResource(Res.string.macro_calories_title),
                        oldValue = current?.caloriesKcal,
                        newValue = preview.caloriesKcal,
                        unit = kcalUnit,
                    )
                    TargetDiffRow(
                        label = stringResource(Res.string.macro_protein_title),
                        oldValue = current?.proteinG,
                        newValue = preview.proteinG,
                        unit = gramsUnit,
                    )
                    TargetDiffRow(
                        label = stringResource(Res.string.macro_carbs_title),
                        oldValue = current?.carbsG,
                        newValue = preview.carbsG,
                        unit = gramsUnit,
                    )
                    TargetDiffRow(
                        label = stringResource(Res.string.macro_fat_title),
                        oldValue = current?.fatG,
                        newValue = preview.fatG,
                        unit = gramsUnit,
                    )
                    TargetDiffRow(
                        label = stringResource(Res.string.macro_water),
                        oldValue = current?.waterGoalMl,
                        newValue = preview.waterGoalMl,
                        unit = mlUnit,
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(vertical = spacing.xs),
                    )

                    Text(
                        text = stringResource(Res.string.settings_profile_recalc_history_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (current?.isCustomOverride == true) {
                        Text(
                            text = stringResource(Res.string.settings_profile_custom_override_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = spacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.End),
                    ) {
                        TextButton(
                            onClick = { onIntent(ProfileSettingsIntent.DismissSaveConfirmation) },
                        ) {
                            Text(text = stringResource(Res.string.date_picker_cancel))
                        }
                        TextButton(
                            onClick = { onIntent(ProfileSettingsIntent.ConfirmSave(recalculateGoals = false)) },
                        ) {
                            Text(text = stringResource(Res.string.settings_profile_confirm_profile_only_action))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onIntent(ProfileSettingsIntent.ConfirmSave(recalculateGoals = true)) },
                ) {
                    Text(text = stringResource(Res.string.settings_profile_confirm_recalc_action))
                }
            },
        )
    }

    val activeMetric = state.activeRulerMetric
    if (activeMetric != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onIntent(ProfileSettingsIntent.DismissMetricSheet) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = when (activeMetric) {
                        ProfileMetricSheet.AGE -> stringResource(Res.string.settings_profile_metric_age)
                        ProfileMetricSheet.HEIGHT -> stringResource(Res.string.settings_profile_metric_height)
                        ProfileMetricSheet.WEIGHT -> stringResource(Res.string.settings_profile_metric_weight)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                when (activeMetric) {
                    ProfileMetricSheet.AGE -> {
                        TactileRulerPicker(
                            value = state.ageYears.toDouble(),
                            onValueChange = { onIntent(ProfileSettingsIntent.UpdateAge(it.roundToInt())) },
                            minValue = OnboardingValidator.MIN_AGE_YEARS.toDouble(),
                            maxValue = OnboardingValidator.MAX_AGE_YEARS.toDouble(),
                            step = 1.0,
                            unitLabel = stringResource(Res.string.unit_years),
                            allowDecimals = false,
                            majorLabelInterval = 5.0,
                            mediumTickInterval = 5.0,
                        )
                    }
                    ProfileMetricSheet.HEIGHT -> {
                        TactileRulerPicker(
                            value = state.heightCm,
                            onValueChange = { onIntent(ProfileSettingsIntent.UpdateHeight(it)) },
                            minValue = OnboardingValidator.MIN_HEIGHT_CM,
                            maxValue = OnboardingValidator.MAX_HEIGHT_CM,
                            step = 1.0,
                            unitLabel = stringResource(Res.string.unit_cm),
                            allowDecimals = false,
                            majorLabelInterval = 10.0,
                            mediumTickInterval = 5.0,
                        )
                    }
                    ProfileMetricSheet.WEIGHT -> {
                        TactileRulerPicker(
                            value = state.weightKg,
                            onValueChange = { onIntent(ProfileSettingsIntent.UpdateWeight(it)) },
                            minValue = OnboardingValidator.MIN_WEIGHT_KG,
                            maxValue = OnboardingValidator.MAX_WEIGHT_KG,
                            step = 0.1,
                            unitLabel = stringResource(Res.string.unit_kg),
                            allowDecimals = true,
                            majorLabelInterval = 1.0,
                            mediumTickInterval = 0.5,
                        )
                    }
                }

                NutriPrimaryButton(
                    text = stringResource(Res.string.settings_profile_sheet_done),
                    onClick = { onIntent(ProfileSettingsIntent.DismissMetricSheet) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MetricValueTile(
    label: String,
    value: String,
    unit: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    NutriSectionCard(
        modifier = modifier.defaultMinSize(minHeight = 80.dp),
        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.md),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.withTabularFigures(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
    }
}

@Composable
internal fun TargetDiffRow(
    label: String,
    oldValue: Int?,
    newValue: Int,
    unit: String,
) {
    val valueText = if (oldValue != null && oldValue != newValue) {
        "$oldValue → $newValue $unit"
    } else {
        "$newValue $unit"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodyMedium.withTabularFigures(),
            color = if (oldValue != null && oldValue != newValue) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun ActivityLevelOptionCard(
    title: String,
    subtitle: String,
    stepsBadge: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NutriSelectionCard(
        title = title,
        subtitle = subtitle,
        supportingBadge = stepsBadge,
        supportingBadgeIcon = Icons.Rounded.DirectionsWalk,
        selected = selected,
        onClick = onClick,
    )
}

private fun formatWeight(weightKg: Double): String {
    val tenths = (weightKg * 10.0).roundToInt()
    val whole = tenths / 10
    val frac = abs(tenths % 10)
    return "$whole.$frac"
}
