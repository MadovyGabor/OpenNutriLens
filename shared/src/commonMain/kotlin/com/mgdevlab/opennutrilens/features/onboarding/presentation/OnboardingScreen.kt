package com.mgdevlab.opennutrilens.features.onboarding.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Male
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriHeroCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriMacroSummaryRow
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriNumberField
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSelectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriStepHeader
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriTextAction
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.presentation.components.ProvideBottomBarHeight
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.back_label
import com.mgdevlab.opennutrilens.resources.macro_carbs
import com.mgdevlab.opennutrilens.resources.macro_fat
import com.mgdevlab.opennutrilens.resources.macro_kcal
import com.mgdevlab.opennutrilens.resources.macro_protein
import com.mgdevlab.opennutrilens.resources.macro_water
import com.mgdevlab.opennutrilens.resources.onboarding_activity_extra_badge
import com.mgdevlab.opennutrilens.resources.onboarding_activity_extra_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_extra_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_light_badge
import com.mgdevlab.opennutrilens.resources.onboarding_activity_light_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_light_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_moderate_badge
import com.mgdevlab.opennutrilens.resources.onboarding_activity_moderate_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_moderate_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_sedentary_badge
import com.mgdevlab.opennutrilens.resources.onboarding_activity_sedentary_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_sedentary_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_badge
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_title
import com.mgdevlab.opennutrilens.resources.onboarding_age_label
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_step1
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_step2
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_step3
import com.mgdevlab.opennutrilens.resources.onboarding_api_guide_title
import com.mgdevlab.opennutrilens.resources.onboarding_api_key_helper
import com.mgdevlab.opennutrilens.resources.onboarding_api_key_label
import com.mgdevlab.opennutrilens.resources.onboarding_api_key_placeholder
import com.mgdevlab.opennutrilens.resources.onboarding_api_key_toggle_visibility
import com.mgdevlab.opennutrilens.resources.onboarding_api_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_api_title
import com.mgdevlab.opennutrilens.resources.onboarding_continue
import com.mgdevlab.opennutrilens.resources.onboarding_custom_calories_label
import com.mgdevlab.opennutrilens.resources.onboarding_custom_carbs_label
import com.mgdevlab.opennutrilens.resources.onboarding_custom_fat_label
import com.mgdevlab.opennutrilens.resources.onboarding_custom_protein_label
import com.mgdevlab.opennutrilens.resources.onboarding_custom_water_label
import com.mgdevlab.opennutrilens.resources.onboarding_fine_tune_toggle
import com.mgdevlab.opennutrilens.resources.onboarding_finish_with_key
import com.mgdevlab.opennutrilens.resources.onboarding_first_name_helper
import com.mgdevlab.opennutrilens.resources.onboarding_first_name_label
import com.mgdevlab.opennutrilens.resources.onboarding_first_name_placeholder
import com.mgdevlab.opennutrilens.resources.onboarding_goal_gain_badge
import com.mgdevlab.opennutrilens.resources.onboarding_goal_gain_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_gain_title
import com.mgdevlab.opennutrilens.resources.onboarding_goal_lose_badge
import com.mgdevlab.opennutrilens.resources.onboarding_goal_lose_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_lose_title
import com.mgdevlab.opennutrilens.resources.onboarding_goal_maintain_badge
import com.mgdevlab.opennutrilens.resources.onboarding_goal_maintain_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_maintain_title
import com.mgdevlab.opennutrilens.resources.onboarding_goal_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_title
import com.mgdevlab.opennutrilens.resources.onboarding_height_label
import com.mgdevlab.opennutrilens.resources.onboarding_lang_en_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_lang_en_title
import com.mgdevlab.opennutrilens.resources.onboarding_lang_hu_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_lang_hu_title
import com.mgdevlab.opennutrilens.resources.onboarding_lang_sk_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_lang_sk_title
import com.mgdevlab.opennutrilens.resources.onboarding_lang_system_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_lang_system_title
import com.mgdevlab.opennutrilens.resources.onboarding_language_heading
import com.mgdevlab.opennutrilens.resources.onboarding_metrics_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_metrics_title
import com.mgdevlab.opennutrilens.resources.onboarding_plan_bmr_tdee
import com.mgdevlab.opennutrilens.resources.onboarding_plan_card_badge_custom
import com.mgdevlab.opennutrilens.resources.onboarding_plan_card_badge_recommended
import com.mgdevlab.opennutrilens.resources.onboarding_plan_card_title
import com.mgdevlab.opennutrilens.resources.onboarding_plan_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_plan_title_default
import com.mgdevlab.opennutrilens.resources.onboarding_plan_title_named
import com.mgdevlab.opennutrilens.resources.onboarding_reset_recommended
import com.mgdevlab.opennutrilens.resources.onboarding_sex_female
import com.mgdevlab.opennutrilens.resources.onboarding_sex_label
import com.mgdevlab.opennutrilens.resources.onboarding_sex_male
import com.mgdevlab.opennutrilens.resources.onboarding_skip_for_now
import com.mgdevlab.opennutrilens.resources.onboarding_step_counter
import com.mgdevlab.opennutrilens.resources.onboarding_weight_label
import com.mgdevlab.opennutrilens.resources.onboarding_welcome_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_welcome_title
import com.mgdevlab.opennutrilens.resources.unit_cm
import com.mgdevlab.opennutrilens.resources.unit_grams
import com.mgdevlab.opennutrilens.resources.unit_kcal
import com.mgdevlab.opennutrilens.resources.unit_kg
import com.mgdevlab.opennutrilens.resources.unit_ml
import com.mgdevlab.opennutrilens.resources.unit_years
import com.mgdevlab.opennutrilens.resources.value_with_unit
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/**
 * Stateful Navigation 3 entrypoint connecting [OnboardingViewModel] and [SnackbarController]
 * to the stateless [OnboardingScreen].
 */
@Composable
fun OnboardingRouteScreen(
    onCompleted: () -> Unit,
    viewModel: OnboardingViewModel = koinViewModel(),
    snackbarController: SnackbarController = koinInject(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                OnboardingEffect.OnboardingCompleted -> onCompleted()
                is OnboardingEffect.ShowError -> {
                    snackbarController.showSnackbar(
                        SnackbarEvent(
                            message = effect.message,
                            kind = SnackbarKind.ERROR,
                        ),
                    )
                }
            }
        }
    }

    ProvideBottomBarHeight(
        if (state.currentStep == OnboardingStep.API_KEY) 144.dp else 88.dp,
    )

    OnboardingScreen(
        state = state,
        onIntent = viewModel::onIntent,
    )
}

/**
 * Stateless MVI UI for the 6-step initial onboarding wizard.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val stepTitle = stepTitleFor(state)
    val stepSubtitle = stepSubtitleFor(state.currentStep)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        topBar = {
            NutriStepHeader(
                currentStep = state.stepIndex,
                totalSteps = state.totalSteps,
                stepCounterText = stringResource(
                    Res.string.onboarding_step_counter,
                    state.stepIndex,
                    state.totalSteps,
                ),
                title = stepTitle,
                subtitle = stepSubtitle,
                onBack = if (state.canGoBack) {
                    { onIntent(OnboardingIntent.PreviousStep) }
                } else {
                    null
                },
                backContentDescription = stringResource(Res.string.back_label),
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
            )
        },
        bottomBar = {
            OnboardingBottomBar(
                state = state,
                onIntent = onIntent,
            )
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = state.currentStep,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { step ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.lg, vertical = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                when (step) {
                    OnboardingStep.LANGUAGE -> LanguageAndNameStep(
                        selectedLanguageTag = state.selectedLanguageTag,
                        firstNameInput = state.firstNameInput,
                        onSelectLanguage = { onIntent(OnboardingIntent.SelectLanguage(it)) },
                        onFirstNameChange = { onIntent(OnboardingIntent.UpdateFirstName(it)) },
                    )

                    OnboardingStep.GOAL -> GoalStep(
                        selectedGoalType = state.selectedGoalType,
                        onSelectGoal = { onIntent(OnboardingIntent.SelectGoal(it)) },
                    )

                    OnboardingStep.BODY_METRICS -> BodyMetricsStep(
                        state = state,
                        onIntent = onIntent,
                    )

                    OnboardingStep.ACTIVITY -> ActivityStep(
                        selectedActivityLevel = state.selectedActivityLevel,
                        onSelectActivity = { onIntent(OnboardingIntent.SelectActivityLevel(it)) },
                    )

                    OnboardingStep.PLAN_SUMMARY -> PlanSummaryStep(
                        state = state,
                        onIntent = onIntent,
                    )

                    OnboardingStep.API_KEY -> ApiKeyStep(
                        state = state,
                        onIntent = onIntent,
                    )
                }
                Spacer(modifier = Modifier.height(spacing.md))
            }
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                if (state.currentStep == OnboardingStep.API_KEY) {
                    NutriPrimaryButton(
                        text = stringResource(Res.string.onboarding_finish_with_key),
                        onClick = { onIntent(OnboardingIntent.CompleteWithApiKey) },
                        enabled = state.apiKeyInput.isNotBlank(),
                        isLoading = state.isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    NutriSecondaryButton(
                        text = stringResource(Res.string.onboarding_skip_for_now),
                        onClick = { onIntent(OnboardingIntent.SkipApiKey) },
                        enabled = !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    NutriPrimaryButton(
                        text = stringResource(Res.string.onboarding_continue),
                        onClick = { onIntent(OnboardingIntent.NextStep) },
                        enabled = !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageAndNameStep(
    selectedLanguageTag: String?,
    firstNameInput: String,
    onSelectLanguage: (String?) -> Unit,
    onFirstNameChange: (String) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = firstNameInput,
        onValueChange = onFirstNameChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        label = { Text(text = stringResource(Res.string.onboarding_first_name_label)) },
        placeholder = { Text(text = stringResource(Res.string.onboarding_first_name_placeholder)) },
        supportingText = { Text(text = stringResource(Res.string.onboarding_first_name_helper)) },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
    )

    Spacer(modifier = Modifier.height(spacing.xs))

    Text(
        text = stringResource(Res.string.onboarding_language_heading),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )

    val languageOptions = listOf(
        Triple(
            null,
            stringResource(Res.string.onboarding_lang_system_title),
            stringResource(Res.string.onboarding_lang_system_subtitle),
        ),
        Triple(
            "en",
            stringResource(Res.string.onboarding_lang_en_title),
            stringResource(Res.string.onboarding_lang_en_subtitle),
        ),
        Triple(
            "hu",
            stringResource(Res.string.onboarding_lang_hu_title),
            stringResource(Res.string.onboarding_lang_hu_subtitle),
        ),
        Triple(
            "sk",
            stringResource(Res.string.onboarding_lang_sk_title),
            stringResource(Res.string.onboarding_lang_sk_subtitle),
        ),
    )

    languageOptions.forEach { (tag, title, subtitle) ->
        NutriSelectionCard(
            title = title,
            subtitle = subtitle,
            leadingIcon = if (tag == null) Icons.Rounded.Language else Icons.Rounded.Translate,
            selected = selectedLanguageTag == tag,
            onClick = { onSelectLanguage(tag) },
        )
    }
}

@Composable
private fun GoalStep(
    selectedGoalType: NutritionGoalType,
    onSelectGoal: (NutritionGoalType) -> Unit,
) {
    val goals = listOf(
        Quad(
            NutritionGoalType.LOSE_WEIGHT,
            stringResource(Res.string.onboarding_goal_lose_title),
            stringResource(Res.string.onboarding_goal_lose_subtitle),
            stringResource(Res.string.onboarding_goal_lose_badge) to Icons.AutoMirrored.Rounded.TrendingDown,
        ),
        Quad(
            NutritionGoalType.MAINTAIN,
            stringResource(Res.string.onboarding_goal_maintain_title),
            stringResource(Res.string.onboarding_goal_maintain_subtitle),
            stringResource(Res.string.onboarding_goal_maintain_badge) to Icons.Rounded.Balance,
        ),
        Quad(
            NutritionGoalType.GAIN_MUSCLE,
            stringResource(Res.string.onboarding_goal_gain_title),
            stringResource(Res.string.onboarding_goal_gain_subtitle),
            stringResource(Res.string.onboarding_goal_gain_badge) to Icons.Rounded.FitnessCenter,
        ),
    )

    goals.forEach { (goal, title, subtitle, badgeAndIcon) ->
        NutriSelectionCard(
            title = title,
            subtitle = subtitle,
            badge = badgeAndIcon.first,
            leadingIcon = badgeAndIcon.second,
            selected = selectedGoalType == goal,
            onClick = { onSelectGoal(goal) },
        )
    }
}

@Composable
private fun BodyMetricsStep(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val focusManager = LocalFocusManager.current

    Text(
        text = stringResource(Res.string.onboarding_sex_label),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        NutriSelectionCard(
            title = stringResource(Res.string.onboarding_sex_male),
            leadingIcon = Icons.Rounded.Male,
            selected = state.selectedSex == BiologicalSex.MALE,
            onClick = { onIntent(OnboardingIntent.SelectSex(BiologicalSex.MALE)) },
            compact = true,
            modifier = Modifier.weight(1f),
        )
        NutriSelectionCard(
            title = stringResource(Res.string.onboarding_sex_female),
            leadingIcon = Icons.Rounded.Female,
            selected = state.selectedSex == BiologicalSex.FEMALE,
            onClick = { onIntent(OnboardingIntent.SelectSex(BiologicalSex.FEMALE)) },
            compact = true,
            modifier = Modifier.weight(1f),
        )
    }

    NutriNumberField(
        value = state.ageInput,
        onValueChange = { onIntent(OnboardingIntent.UpdateAge(it)) },
        label = stringResource(Res.string.onboarding_age_label),
        unitSuffix = stringResource(Res.string.unit_years),
        errorMessage = state.ageError?.asString(),
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Next,
    )

    NutriNumberField(
        value = state.heightInput,
        onValueChange = { onIntent(OnboardingIntent.UpdateHeight(it)) },
        label = stringResource(Res.string.onboarding_height_label),
        unitSuffix = stringResource(Res.string.unit_cm),
        errorMessage = state.heightError?.asString(),
        keyboardType = KeyboardType.Decimal,
        imeAction = ImeAction.Next,
    )

    NutriNumberField(
        value = state.weightInput,
        onValueChange = { onIntent(OnboardingIntent.UpdateWeight(it)) },
        label = stringResource(Res.string.onboarding_weight_label),
        unitSuffix = stringResource(Res.string.unit_kg),
        errorMessage = state.weightError?.asString(),
        keyboardType = KeyboardType.Decimal,
        imeAction = ImeAction.Done,
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                onIntent(OnboardingIntent.NextStep)
            },
        ),
    )
}

@Composable
private fun ActivityStep(
    selectedActivityLevel: ActivityLevel,
    onSelectActivity: (ActivityLevel) -> Unit,
) {
    val options = listOf(
        Quad(
            ActivityLevel.SEDENTARY,
            stringResource(Res.string.onboarding_activity_sedentary_title),
            stringResource(Res.string.onboarding_activity_sedentary_subtitle),
            stringResource(Res.string.onboarding_activity_sedentary_badge) to Icons.Rounded.Weekend,
        ),
        Quad(
            ActivityLevel.LIGHTLY_ACTIVE,
            stringResource(Res.string.onboarding_activity_light_title),
            stringResource(Res.string.onboarding_activity_light_subtitle),
            stringResource(Res.string.onboarding_activity_light_badge) to Icons.AutoMirrored.Rounded.DirectionsWalk,
        ),
        Quad(
            ActivityLevel.MODERATELY_ACTIVE,
            stringResource(Res.string.onboarding_activity_moderate_title),
            stringResource(Res.string.onboarding_activity_moderate_subtitle),
            stringResource(Res.string.onboarding_activity_moderate_badge) to Icons.AutoMirrored.Rounded.DirectionsRun,
        ),
        Quad(
            ActivityLevel.VERY_ACTIVE,
            stringResource(Res.string.onboarding_activity_very_title),
            stringResource(Res.string.onboarding_activity_very_subtitle),
            stringResource(Res.string.onboarding_activity_very_badge) to Icons.Rounded.Bolt,
        ),
        Quad(
            ActivityLevel.EXTRA_ACTIVE,
            stringResource(Res.string.onboarding_activity_extra_title),
            stringResource(Res.string.onboarding_activity_extra_subtitle),
            stringResource(Res.string.onboarding_activity_extra_badge) to Icons.Rounded.LocalFireDepartment,
        ),
    )

    options.forEach { (level, title, subtitle, badgeAndIcon) ->
        NutriSelectionCard(
            title = title,
            subtitle = subtitle,
            badge = badgeAndIcon.first,
            leadingIcon = badgeAndIcon.second,
            selected = selectedActivityLevel == level,
            onClick = { onSelectActivity(level) },
        )
    }
}

@Composable
private fun PlanSummaryStep(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val plan = state.calculatedPlan
    val kcalUnit = stringResource(Res.string.unit_kcal)
    val gramsUnit = stringResource(Res.string.unit_grams)
    val mlUnit = stringResource(Res.string.unit_ml)

    NutriHeroCard(
        title = stringResource(Res.string.onboarding_plan_card_title),
        subtitle = plan?.let {
            stringResource(Res.string.onboarding_plan_bmr_tdee, it.bmrKcal, it.tdeeKcal)
        },
        headerTrailing = {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = if (state.isCustomOverride) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
            ) {
                Text(
                    text = stringResource(
                        if (state.isCustomOverride) {
                            Res.string.onboarding_plan_card_badge_custom
                        } else {
                            Res.string.onboarding_plan_card_badge_recommended
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isCustomOverride) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.xs),
                )
            }
        },
    ) {
        NutriMacroSummaryRow(
            caloriesLabel = stringResource(Res.string.macro_kcal),
            caloriesValue = stringResource(Res.string.value_with_unit, state.displayCaloriesKcal, kcalUnit),
            proteinLabel = stringResource(Res.string.macro_protein),
            proteinValue = stringResource(Res.string.value_with_unit, state.displayProteinG, gramsUnit),
            carbsLabel = stringResource(Res.string.macro_carbs),
            carbsValue = stringResource(Res.string.value_with_unit, state.displayCarbsG, gramsUnit),
            fatLabel = stringResource(Res.string.macro_fat),
            fatValue = stringResource(Res.string.value_with_unit, state.displayFatG, gramsUnit),
            waterLabel = stringResource(Res.string.macro_water),
            waterValue = stringResource(Res.string.value_with_unit, state.displayWaterMl, mlUnit),
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onIntent(OnboardingIntent.ToggleFineTuning) },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(Res.string.onboarding_fine_tune_toggle),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (state.isFineTuningExpanded) {
                    Icons.Rounded.ExpandLess
                } else {
                    Icons.Rounded.ExpandMore
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    AnimatedVisibility(visible = state.isFineTuningExpanded) {
        val focusManager = LocalFocusManager.current
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            NutriNumberField(
                value = state.customCaloriesInput,
                onValueChange = { onIntent(OnboardingIntent.UpdateCustomCalories(it)) },
                label = stringResource(Res.string.onboarding_custom_calories_label),
                unitSuffix = kcalUnit,
                errorMessage = state.customCaloriesError?.asString(),
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NutriNumberField(
                    value = state.customProteinInput,
                    onValueChange = { onIntent(OnboardingIntent.UpdateCustomProtein(it)) },
                    label = stringResource(Res.string.onboarding_custom_protein_label),
                    unitSuffix = gramsUnit,
                    errorMessage = state.customProteinError?.asString(),
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f),
                )
                NutriNumberField(
                    value = state.customCarbsInput,
                    onValueChange = { onIntent(OnboardingIntent.UpdateCustomCarbs(it)) },
                    label = stringResource(Res.string.onboarding_custom_carbs_label),
                    unitSuffix = gramsUnit,
                    errorMessage = state.customCarbsError?.asString(),
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NutriNumberField(
                    value = state.customFatInput,
                    onValueChange = { onIntent(OnboardingIntent.UpdateCustomFat(it)) },
                    label = stringResource(Res.string.onboarding_custom_fat_label),
                    unitSuffix = gramsUnit,
                    errorMessage = state.customFatError?.asString(),
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                    modifier = Modifier.weight(1f),
                )
                NutriNumberField(
                    value = state.customWaterInput,
                    onValueChange = { onIntent(OnboardingIntent.UpdateCustomWater(it)) },
                    label = stringResource(Res.string.onboarding_custom_water_label),
                    unitSuffix = mlUnit,
                    errorMessage = state.customWaterError?.asString(),
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.weight(1f),
                )
            }
            if (state.isCustomOverride) {
                NutriTextAction(
                    text = stringResource(Res.string.onboarding_reset_recommended),
                    onClick = { onIntent(OnboardingIntent.ResetCustomMacros) },
                    leadingIcon = Icons.Rounded.RestartAlt,
                )
            }
        }
    }
}

@Composable
private fun ApiKeyStep(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val focusManager = LocalFocusManager.current

    NutriHeroCard(
        title = stringResource(Res.string.onboarding_api_guide_title),
        headerTrailing = {
            Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
        },
    ) {
        Text(
            text = stringResource(Res.string.onboarding_api_guide_step1),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(Res.string.onboarding_api_guide_step2),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(Res.string.onboarding_api_guide_step3),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    val apiError = state.apiKeyError?.asString()
    OutlinedTextField(
        value = state.apiKeyInput,
        onValueChange = { onIntent(OnboardingIntent.UpdateApiKey(it)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isSubmitting,
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyLarge.withTabularFigures(),
        label = { Text(text = stringResource(Res.string.onboarding_api_key_label)) },
        placeholder = { Text(text = stringResource(Res.string.onboarding_api_key_placeholder)) },
        visualTransformation = if (state.isApiKeyVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = { onIntent(OnboardingIntent.ToggleApiKeyVisibility) }) {
                Icon(
                    imageVector = if (state.isApiKeyVisible) {
                        Icons.Rounded.VisibilityOff
                    } else {
                        Icons.Rounded.Visibility
                    },
                    contentDescription = stringResource(Res.string.onboarding_api_key_toggle_visibility),
                )
            }
        },
        isError = apiError != null,
        supportingText = {
            Text(
                text = apiError ?: stringResource(Res.string.onboarding_api_key_helper),
                style = MaterialTheme.typography.bodySmall,
                color = if (apiError != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
    )
}

@Composable
private fun stepTitleFor(state: OnboardingState): String = when (state.currentStep) {
    OnboardingStep.LANGUAGE -> stringResource(Res.string.onboarding_welcome_title)
    OnboardingStep.GOAL -> stringResource(Res.string.onboarding_goal_title)
    OnboardingStep.BODY_METRICS -> stringResource(Res.string.onboarding_metrics_title)
    OnboardingStep.ACTIVITY -> stringResource(Res.string.onboarding_activity_title)
    OnboardingStep.PLAN_SUMMARY -> {
        val trimmedName = state.firstNameInput.trim()
        if (trimmedName.isNotEmpty()) {
            stringResource(Res.string.onboarding_plan_title_named, trimmedName)
        } else {
            stringResource(Res.string.onboarding_plan_title_default)
        }
    }
    OnboardingStep.API_KEY -> stringResource(Res.string.onboarding_api_title)
}

@Composable
private fun stepSubtitleFor(step: OnboardingStep): String = when (step) {
    OnboardingStep.LANGUAGE -> stringResource(Res.string.onboarding_welcome_subtitle)
    OnboardingStep.GOAL -> stringResource(Res.string.onboarding_goal_subtitle)
    OnboardingStep.BODY_METRICS -> stringResource(Res.string.onboarding_metrics_subtitle)
    OnboardingStep.ACTIVITY -> stringResource(Res.string.onboarding_activity_subtitle)
    OnboardingStep.PLAN_SUMMARY -> stringResource(Res.string.onboarding_plan_subtitle)
    OnboardingStep.API_KEY -> stringResource(Res.string.onboarding_api_subtitle)
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)
