package com.mgdevlab.opennutrilens.features.onboarding.presentation

import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType

/**
 * Steps in the 6-step initial onboarding wizard.
 */
enum class OnboardingStep {
    LANGUAGE,
    GOAL,
    BODY_METRICS,
    ACTIVITY,
    PLAN_SUMMARY,
    API_KEY,
}

/**
 * Immutable MVI UI state for the Onboarding wizard.
 */
data class OnboardingState(
    val currentStep: OnboardingStep = OnboardingStep.LANGUAGE,
    val selectedLanguageTag: String? = null,
    val firstNameInput: String = "",
    val selectedGoalType: NutritionGoalType = NutritionGoalType.MAINTAIN,
    val selectedSex: BiologicalSex = BiologicalSex.MALE,
    val ageInput: String = "",
    val heightInput: String = "",
    val weightInput: String = "",
    val ageError: UiText? = null,
    val heightError: UiText? = null,
    val weightError: UiText? = null,
    val selectedActivityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val calculatedPlan: NutritionPlan? = null,
    val isFineTuningExpanded: Boolean = false,
    val isCustomOverride: Boolean = false,
    val customCaloriesInput: String = "",
    val customProteinInput: String = "",
    val customCarbsInput: String = "",
    val customFatInput: String = "",
    val customWaterInput: String = "",
    val customCaloriesError: UiText? = null,
    val customProteinError: UiText? = null,
    val customCarbsError: UiText? = null,
    val customFatError: UiText? = null,
    val customWaterError: UiText? = null,
    val apiKeyInput: String = "",
    val isApiKeyVisible: Boolean = false,
    val apiKeyError: UiText? = null,
    val isSubmitting: Boolean = false,
) {
    val stepIndex: Int
        get() = currentStep.ordinal + 1

    val totalSteps: Int
        get() = OnboardingStep.entries.size

    val canGoBack: Boolean
        get() = currentStep != OnboardingStep.LANGUAGE && !isSubmitting

    val displayCaloriesKcal: Int
        get() = effectiveValue(customCaloriesInput, calculatedPlan?.caloriesKcal ?: 0)

    val displayProteinG: Int
        get() = effectiveValue(customProteinInput, calculatedPlan?.proteinG ?: 0)

    val displayCarbsG: Int
        get() = effectiveValue(customCarbsInput, calculatedPlan?.carbsG ?: 0)

    val displayFatG: Int
        get() = effectiveValue(customFatInput, calculatedPlan?.fatG ?: 0)

    val displayWaterMl: Int
        get() = effectiveValue(customWaterInput, calculatedPlan?.waterGoalMl ?: 0)

    private fun effectiveValue(customRaw: String, fallback: Int): Int {
        if (!isCustomOverride) return fallback
        val parsed = customRaw.trim().toIntOrNull()
        return if (parsed != null && parsed > 0) parsed else fallback
    }
}

/**
 * User intents handled by [OnboardingViewModel].
 */
sealed interface OnboardingIntent {
    data class SelectLanguage(val languageTag: String?) : OnboardingIntent
    data class UpdateFirstName(val value: String) : OnboardingIntent
    data class SelectGoal(val goalType: NutritionGoalType) : OnboardingIntent
    data class SelectSex(val sex: BiologicalSex) : OnboardingIntent
    data class UpdateAge(val value: String) : OnboardingIntent
    data class UpdateHeight(val value: String) : OnboardingIntent
    data class UpdateWeight(val value: String) : OnboardingIntent
    data class SelectActivityLevel(val activityLevel: ActivityLevel) : OnboardingIntent
    data object ToggleFineTuning : OnboardingIntent
    data class UpdateCustomCalories(val value: String) : OnboardingIntent
    data class UpdateCustomProtein(val value: String) : OnboardingIntent
    data class UpdateCustomCarbs(val value: String) : OnboardingIntent
    data class UpdateCustomFat(val value: String) : OnboardingIntent
    data class UpdateCustomWater(val value: String) : OnboardingIntent
    data object ResetCustomMacros : OnboardingIntent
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
