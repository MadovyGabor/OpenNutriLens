package com.mgdevlab.opennutrilens.features.onboarding.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Female
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Male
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mgdevlab.opennutrilens.core.designsystem.OpenNutriLensTheme
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriPrimaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSecondaryButton
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriSelectionCard
import com.mgdevlab.opennutrilens.core.designsystem.components.NutriStepHeader
import com.mgdevlab.opennutrilens.core.designsystem.withTabularFigures
import com.mgdevlab.opennutrilens.core.presentation.components.ProvideBottomBarHeight
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.presentation.components.AnimatedPlanSummaryCard
import com.mgdevlab.opennutrilens.features.onboarding.presentation.components.TactileRulerPicker
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.app_logo
import com.mgdevlab.opennutrilens.resources.app_name
import com.mgdevlab.opennutrilens.resources.back_label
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
import com.mgdevlab.opennutrilens.resources.onboarding_activity_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_title
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_steps
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_activity_very_title
import com.mgdevlab.opennutrilens.resources.onboarding_age_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_age_title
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
import com.mgdevlab.opennutrilens.resources.onboarding_finish_with_key
import com.mgdevlab.opennutrilens.resources.onboarding_gender_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_gender_title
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
import com.mgdevlab.opennutrilens.resources.onboarding_goal_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_goal_title
import com.mgdevlab.opennutrilens.resources.onboarding_height_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_height_title
import com.mgdevlab.opennutrilens.resources.onboarding_open_ai_studio
import com.mgdevlab.opennutrilens.resources.onboarding_plan_title
import com.mgdevlab.opennutrilens.resources.onboarding_sex_female
import com.mgdevlab.opennutrilens.resources.onboarding_sex_male
import com.mgdevlab.opennutrilens.resources.onboarding_skip_for_now
import com.mgdevlab.opennutrilens.resources.onboarding_step_counter
import com.mgdevlab.opennutrilens.resources.onboarding_weight_subtitle
import com.mgdevlab.opennutrilens.resources.onboarding_weight_title
import com.mgdevlab.opennutrilens.resources.onboarding_welcome_cta
import com.mgdevlab.opennutrilens.resources.onboarding_welcome_motto
import com.mgdevlab.opennutrilens.resources.unit_cm
import com.mgdevlab.opennutrilens.resources.unit_kg
import com.mgdevlab.opennutrilens.resources.unit_years
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private const val AI_STUDIO_URL = "https://aistudio.google.com/apikey"
private const val MAX_RULER_WEIGHT_KG = 250.0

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
 * Stateless MVI UI for the redesigned 9-step onboarding wizard.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (state.showStepHeader) {
                NutriStepHeader(
                    currentStep = state.progressStepIndex,
                    totalSteps = state.progressTotalSteps,
                    stepCounterText = stringResource(
                        Res.string.onboarding_step_counter,
                        state.progressStepIndex,
                        state.progressTotalSteps,
                    ),
                    onBack = if (state.canGoBack) {
                        { onIntent(OnboardingIntent.PreviousStep) }
                    } else {
                        null
                    },
                    backContentDescription = stringResource(Res.string.back_label),
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = spacing.lg, vertical = spacing.sm),
                )
            }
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
            transitionSpec = {
                val forward = targetState.ordinal >= initialState.ordinal
                val offsetSign = if (forward) 1 else -1
                (slideInHorizontally { width -> offsetSign * (width / 4) } + fadeIn())
                    .togetherWith(slideOutHorizontally { width -> -offsetSign * (width / 4) } + fadeOut())
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { step ->
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWelcomeStep = step == OnboardingStep.WELCOME
                val isPickerStep = step in setOf(
                    OnboardingStep.AGE,
                    OnboardingStep.HEIGHT,
                    OnboardingStep.WEIGHT,
                )
                val isGenderStep = step == OnboardingStep.GENDER

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing.lg, vertical = spacing.sm),
                    verticalArrangement = if (isWelcomeStep) {
                        Arrangement.spacedBy(spacing.lg, Alignment.CenterVertically)
                    } else {
                        Arrangement.Top
                    },
                    horizontalAlignment = if (isWelcomeStep) {
                        Alignment.CenterHorizontally
                    } else {
                        Alignment.Start
                    },
                ) {
                    val isCenteredStep = isPickerStep || isGenderStep
                    if (!isWelcomeStep && !isCenteredStep) {
                        Spacer(modifier = Modifier.height(spacing.xs))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Text(
                                text = stepTitleFor(step),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = if (step == OnboardingStep.PLAN_SUMMARY) {
                                    TextAlign.Center
                                } else {
                                    TextAlign.Start
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            stepSubtitleFor(step)?.let { subtitle ->
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(spacing.lg))
                    } else if (isCenteredStep) {
                        Spacer(modifier = Modifier.height(spacing.xxl + spacing.lg))
                        Text(
                            text = stepTitleFor(step),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(spacing.xl))
                    }

                    when (step) {
                        OnboardingStep.WELCOME -> WelcomeStep()

                        OnboardingStep.GOAL -> GoalStep(
                            selectedGoalType = state.selectedGoalType,
                            onSelectGoal = { onIntent(OnboardingIntent.SelectGoal(it)) },
                        )

                        OnboardingStep.GENDER -> GenderStep(
                            selectedSex = state.selectedSex,
                            onSelectSex = { onIntent(OnboardingIntent.SelectSex(it)) },
                        )

                        OnboardingStep.AGE -> TactileRulerPicker(
                            value = state.ageYears.toDouble(),
                            onValueChange = { onIntent(OnboardingIntent.UpdateAge(it.roundToInt())) },
                            minValue = OnboardingValidator.MIN_AGE_YEARS.toDouble(),
                            maxValue = OnboardingValidator.MAX_AGE_YEARS.toDouble(),
                            step = 1.0,
                            unitLabel = stringResource(Res.string.unit_years),
                            allowDecimals = false,
                            majorLabelInterval = 5.0,
                            mediumTickInterval = 5.0,
                        )

                        OnboardingStep.HEIGHT -> TactileRulerPicker(
                            value = state.heightCm.toDouble(),
                            onValueChange = { onIntent(OnboardingIntent.UpdateHeight(it.roundToInt())) },
                            minValue = OnboardingValidator.MIN_HEIGHT_CM,
                            maxValue = OnboardingValidator.MAX_HEIGHT_CM,
                            step = 1.0,
                            unitLabel = stringResource(Res.string.unit_cm),
                            allowDecimals = false,
                            majorLabelInterval = 10.0,
                            mediumTickInterval = 5.0,
                        )

                        OnboardingStep.WEIGHT -> TactileRulerPicker(
                            value = state.weightKg,
                            onValueChange = { onIntent(OnboardingIntent.UpdateWeight(it)) },
                            minValue = OnboardingValidator.MIN_WEIGHT_KG,
                            maxValue = MAX_RULER_WEIGHT_KG,
                            step = 0.5,
                            unitLabel = stringResource(Res.string.unit_kg),
                            allowDecimals = true,
                            majorLabelInterval = 5.0,
                            mediumTickInterval = 1.0,
                        )

                        OnboardingStep.ACTIVITY -> ActivityStep(
                            selectedActivityLevel = state.selectedActivityLevel,
                            onSelectActivity = { onIntent(OnboardingIntent.SelectActivityLevel(it)) },
                        )

                        OnboardingStep.PLAN_SUMMARY -> {
                            state.calculatedPlan?.let { plan ->
                                AnimatedPlanSummaryCard(
                                    plan = plan,
                                    goalType = state.selectedGoalType,
                                    showCreatineToggle = state.supportsCreatineToggle,
                                    isTakingCreatine = state.isTakingCreatine,
                                    onToggleCreatine = { onIntent(OnboardingIntent.ToggleCreatine) },
                                )
                            }
                        }

                        OnboardingStep.API_KEY -> ApiKeyStep(
                            state = state,
                            onIntent = onIntent,
                        )
                    }

                    if (isCenteredStep) {
                        stepSubtitleFor(step)?.let { subtitle ->
                            Spacer(modifier = Modifier.height(spacing.xl))
                            OnboardingInfoTipBox(text = subtitle)
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.md))
                }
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
            if (state.showStepHeader) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                when (state.currentStep) {
                    OnboardingStep.WELCOME -> {
                        NutriPrimaryButton(
                            text = stringResource(Res.string.onboarding_welcome_cta),
                            onClick = { onIntent(OnboardingIntent.NextStep) },
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    OnboardingStep.API_KEY -> {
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
                    }

                    else -> {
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
}

@Composable
private fun WelcomeStep() {
    val spacing = OpenNutriLensTheme.spacing
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    val secondaryGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        Box(
            modifier = Modifier
                .size(220.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow, secondaryGlow, Color.Transparent),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(112.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.app_logo),
                    contentDescription = stringResource(Res.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.large),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.onboarding_welcome_motto),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = spacing.md),
            )
        }
    }
}

@Composable
private fun GoalStep(
    selectedGoalType: NutritionGoalType,
    onSelectGoal: (NutritionGoalType) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val goals = listOf(
        GoalOption(
            type = NutritionGoalType.LOSE_WEIGHT,
            title = stringResource(Res.string.onboarding_goal_lose_title),
            subtitle = stringResource(Res.string.onboarding_goal_lose_subtitle),
            badge = stringResource(Res.string.onboarding_goal_lose_badge),
            icon = Icons.AutoMirrored.Rounded.TrendingDown,
        ),
        GoalOption(
            type = NutritionGoalType.BODY_RECOMP,
            title = stringResource(Res.string.onboarding_goal_recomp_title),
            subtitle = stringResource(Res.string.onboarding_goal_recomp_subtitle),
            badge = stringResource(Res.string.onboarding_goal_recomp_badge),
            icon = Icons.Rounded.Bolt,
        ),
        GoalOption(
            type = NutritionGoalType.MAINTAIN,
            title = stringResource(Res.string.onboarding_goal_maintain_title),
            subtitle = stringResource(Res.string.onboarding_goal_maintain_subtitle),
            badge = stringResource(Res.string.onboarding_goal_maintain_badge),
            icon = Icons.Rounded.Balance,
        ),
        GoalOption(
            type = NutritionGoalType.GAIN_MUSCLE,
            title = stringResource(Res.string.onboarding_goal_gain_title),
            subtitle = stringResource(Res.string.onboarding_goal_gain_subtitle),
            badge = stringResource(Res.string.onboarding_goal_gain_badge),
            icon = Icons.Rounded.FitnessCenter,
        ),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        goals.forEach { option ->
            NutriSelectionCard(
                title = option.title,
                subtitle = option.subtitle,
                badge = option.badge,
                leadingIcon = option.icon,
                selected = selectedGoalType == option.type,
                onClick = { onSelectGoal(option.type) },
            )
        }
    }
}

@Composable
private fun GenderStep(
    selectedSex: BiologicalSex,
    onSelectSex: (BiologicalSex) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        GenderTile(
            label = stringResource(Res.string.onboarding_sex_male),
            icon = Icons.Rounded.Male,
            selected = selectedSex == BiologicalSex.MALE,
            onClick = { onSelectSex(BiologicalSex.MALE) },
            modifier = Modifier.weight(1f),
        )
        GenderTile(
            label = stringResource(Res.string.onboarding_sex_female),
            icon = Icons.Rounded.Female,
            selected = selectedSex == BiologicalSex.FEMALE,
            onClick = { onSelectSex(BiologicalSex.FEMALE) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun GenderTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val border = if (selected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = border,
        modifier = modifier
            .height(176.dp)
            .semantics {
                this.selected = selected
                this.role = Role.RadioButton
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(spacing.lg),
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp),
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape,
                        ),
                )
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onSecondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(30.dp),
                    )
                }

                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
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

@Composable
private fun ActivityStep(
    selectedActivityLevel: ActivityLevel,
    onSelectActivity: (ActivityLevel) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val options = listOf(
        ActivityOption(
            level = ActivityLevel.SEDENTARY,
            title = stringResource(Res.string.onboarding_activity_sedentary_title),
            subtitle = stringResource(Res.string.onboarding_activity_sedentary_subtitle),
            stepsBadge = stringResource(Res.string.onboarding_activity_sedentary_steps),
            icon = Icons.Rounded.Weekend,
        ),
        ActivityOption(
            level = ActivityLevel.LIGHTLY_ACTIVE,
            title = stringResource(Res.string.onboarding_activity_light_title),
            subtitle = stringResource(Res.string.onboarding_activity_light_subtitle),
            stepsBadge = stringResource(Res.string.onboarding_activity_light_steps),
            icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
        ),
        ActivityOption(
            level = ActivityLevel.MODERATELY_ACTIVE,
            title = stringResource(Res.string.onboarding_activity_moderate_title),
            subtitle = stringResource(Res.string.onboarding_activity_moderate_subtitle),
            stepsBadge = stringResource(Res.string.onboarding_activity_moderate_steps),
            icon = Icons.AutoMirrored.Rounded.DirectionsRun,
        ),
        ActivityOption(
            level = ActivityLevel.VERY_ACTIVE,
            title = stringResource(Res.string.onboarding_activity_very_title),
            subtitle = stringResource(Res.string.onboarding_activity_very_subtitle),
            stepsBadge = stringResource(Res.string.onboarding_activity_very_steps),
            icon = Icons.Rounded.Bolt,
        ),
        ActivityOption(
            level = ActivityLevel.EXTRA_ACTIVE,
            title = stringResource(Res.string.onboarding_activity_extra_title),
            subtitle = stringResource(Res.string.onboarding_activity_extra_subtitle),
            stepsBadge = stringResource(Res.string.onboarding_activity_extra_steps),
            icon = Icons.Rounded.LocalFireDepartment,
        ),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        options.forEach { option ->
            NutriSelectionCard(
                title = option.title,
                subtitle = option.subtitle,
                supportingBadge = option.stepsBadge,
                supportingBadgeIcon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                leadingIcon = option.icon,
                selected = selectedActivityLevel == option.level,
                onClick = { onSelectActivity(option.level) },
            )
        }
    }
}

@Composable
private fun ApiKeyStep(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
) {
    val spacing = OpenNutriLensTheme.spacing
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        NutriSecondaryButton(
            text = stringResource(Res.string.onboarding_open_ai_studio),
            onClick = {
                try {
                    uriHandler.openUri(AI_STUDIO_URL)
                } catch (_: Throwable) {
                    // Ignore if no browser/handler is available on device.
                }
            },
            leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable { onIntent(OnboardingIntent.ToggleApiGuide) },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.onboarding_api_guide_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (state.isApiGuideExpanded) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.ExpandMore
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(visible = state.isApiGuideExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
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
                }
            }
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
                IconButton(
                    onClick = { onIntent(OnboardingIntent.ToggleApiKeyVisibility) },
                    modifier = Modifier.size(spacing.touchTargetMin),
                ) {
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (apiError != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = if (state.isApiKeyVisible) {
                    KeyboardType.Ascii
                } else {
                    KeyboardType.Password
                },
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        )
    }
}

@Composable
private fun OnboardingInfoTipBox(
    text: String,
    modifier: Modifier = Modifier,
) {
    val spacing = OpenNutriLensTheme.spacing
    Surface(
        modifier = modifier.fillMaxWidth(),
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
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun stepTitleFor(step: OnboardingStep): String = when (step) {
    OnboardingStep.WELCOME -> stringResource(Res.string.app_name)
    OnboardingStep.GOAL -> stringResource(Res.string.onboarding_goal_title)
    OnboardingStep.GENDER -> stringResource(Res.string.onboarding_gender_title)
    OnboardingStep.AGE -> stringResource(Res.string.onboarding_age_title)
    OnboardingStep.HEIGHT -> stringResource(Res.string.onboarding_height_title)
    OnboardingStep.WEIGHT -> stringResource(Res.string.onboarding_weight_title)
    OnboardingStep.ACTIVITY -> stringResource(Res.string.onboarding_activity_title)
    OnboardingStep.PLAN_SUMMARY -> stringResource(Res.string.onboarding_plan_title)
    OnboardingStep.API_KEY -> stringResource(Res.string.onboarding_api_title)
}

@Composable
private fun stepSubtitleFor(step: OnboardingStep): String? = when (step) {
    OnboardingStep.WELCOME -> null
    OnboardingStep.GOAL -> stringResource(Res.string.onboarding_goal_subtitle)
    OnboardingStep.GENDER -> stringResource(Res.string.onboarding_gender_subtitle)
    OnboardingStep.AGE -> stringResource(Res.string.onboarding_age_subtitle)
    OnboardingStep.HEIGHT -> stringResource(Res.string.onboarding_height_subtitle)
    OnboardingStep.WEIGHT -> stringResource(Res.string.onboarding_weight_subtitle)
    OnboardingStep.ACTIVITY -> stringResource(Res.string.onboarding_activity_subtitle)
    OnboardingStep.PLAN_SUMMARY -> null
    OnboardingStep.API_KEY -> stringResource(Res.string.onboarding_api_subtitle)
}

private data class GoalOption(
    val type: NutritionGoalType,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
)

private data class ActivityOption(
    val level: ActivityLevel,
    val title: String,
    val subtitle: String,
    val stepsBadge: String,
    val icon: ImageVector,
)
