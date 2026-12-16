package com.mgdevlab.opennutrilens.features.onboarding.presentation

import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType

/**
 * Steps in the 9-step single-decision-per-screen onboarding wizard.
 */
enum class OnboardingStep {
    WELCOME,
    GOAL,
    GENDER,
    AGE,
    HEIGHT,
    WEIGHT,
    ACTIVITY,
    PLAN_SUMMARY,
    API_KEY,
}

/**
 * Immutable MVI UI state for the redesigned 9-step onboarding wizard.
 */
data class OnboardingState(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val selectedGoalType: NutritionGoalType = NutritionGoalType.MAINTAIN,
    val selectedSex: BiologicalSex = BiologicalSex.MALE,
    val ageYears: Int = DEFAULT_AGE_YEARS,
    val heightCm: Int = DEFAULT_HEIGHT_CM,
    val weightKg: Double = DEFAULT_WEIGHT_KG,
    val selectedActivityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val isTakingCreatine: Boolean = false,
    val calculatedPlan: NutritionPlan? = null,
    val apiKeyInput: String = "",
    val isApiKeyVisible: Boolean = false,
    val apiKeyError: UiText? = null,
    val isApiGuideExpanded: Boolean = false,
    val isSubmitting: Boolean = false,
) {
    val showStepHeader: Boolean
        get() = currentStep != OnboardingStep.WELCOME

    val progressStepIndex: Int
        get() = currentStep.ordinal

    val progressTotalSteps: Int
        get() = OnboardingStep.entries.size - 1

    val canGoBack: Boolean
        get() = currentStep != OnboardingStep.WELCOME && !isSubmitting

    val supportsCreatineToggle: Boolean
        get() = selectedGoalType == NutritionGoalType.GAIN_MUSCLE ||
            selectedGoalType == NutritionGoalType.BODY_RECOMP

    companion object {
        const val DEFAULT_AGE_YEARS = 28
        const val DEFAULT_HEIGHT_CM = 175
        const val DEFAULT_WEIGHT_KG = 70.0
    }
}

/**
 * User intents handled by [OnboardingViewModel].
 */
sealed interface OnboardingIntent {
    data class SelectGoal(val goalType: NutritionGoalType) : OnboardingIntent
    data class SelectSex(val sex: BiologicalSex) : OnboardingIntent
    data class UpdateAge(val ageYears: Int) : OnboardingIntent
    data class UpdateHeight(val heightCm: Int) : OnboardingIntent
    data class UpdateWeight(val weightKg: Double) : OnboardingIntent
    data class SelectActivityLevel(val activityLevel: ActivityLevel) : OnboardingIntent
    data object ToggleCreatine : OnboardingIntent
    data object ToggleApiGuide : OnboardingIntent
    data class UpdateApiKey(val value: String) : OnboardingIntent
    data object ToggleApiKeyVisibility : OnboardingIntent
    data object NextStep : OnboardingIntent
    data object PreviousStep : OnboardingIntent
    data object CompleteWithApiKey : OnboardingIntent
    data object SkipApiKey : OnboardingIntent
}

/**
 * One-shot navigation and feedback effects emitted by [OnboardingViewModel].
 */
sealed interface OnboardingEffect {
    data object OnboardingCompleted : OnboardingEffect
    data class ShowError(val message: UiText) : OnboardingEffect
}
