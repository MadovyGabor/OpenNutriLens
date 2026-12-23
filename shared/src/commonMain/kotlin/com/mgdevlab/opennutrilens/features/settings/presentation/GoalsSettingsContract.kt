package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.features.onboarding.domain.MacroValueValidationError
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile

/**
 * UI state for the Goals & Plan Settings sub-screen.
 */
data class GoalsSettingsState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val profile: UserProfile? = null,
    val initialGoals: DailyGoals? = null,
    val initialGoalType: NutritionGoalType = NutritionGoalType.MAINTAIN,
    val selectedGoalType: NutritionGoalType = NutritionGoalType.MAINTAIN,
    val recommendedPlan: NutritionPlan? = null,
    val caloriesInput: String = "",
    val proteinInput: String = "",
    val carbsInput: String = "",
    val fatInput: String = "",
    val waterInput: String = "",
    val caloriesError: MacroValueValidationError? = null,
    val proteinError: MacroValueValidationError? = null,
    val carbsError: MacroValueValidationError? = null,
    val fatError: MacroValueValidationError? = null,
    val waterError: MacroValueValidationError? = null,
    val isCustomOverride: Boolean = false,
    val isTakingCreatine: Boolean = false,
    val initialIsTakingCreatine: Boolean = false,
    val showSaveConfirmation: Boolean = false,
    val pendingValidatedGoals: DailyGoals? = null,
) {
    val supportsCreatineToggle: Boolean
        get() = selectedGoalType == NutritionGoalType.GAIN_MUSCLE ||
            selectedGoalType == NutritionGoalType.BODY_RECOMP
    val displayCalories: Int
        get() = caloriesInput.trim().toIntOrNull()?.takeIf { it > 0 } ?: recommendedPlan?.caloriesKcal ?: 0

    val displayProtein: Int
        get() = proteinInput.trim().toIntOrNull()?.takeIf { it > 0 } ?: recommendedPlan?.proteinG ?: 0

    val displayCarbs: Int
        get() = carbsInput.trim().toIntOrNull()?.takeIf { it > 0 } ?: recommendedPlan?.carbsG ?: 0

    val displayFat: Int
        get() = fatInput.trim().toIntOrNull()?.takeIf { it > 0 } ?: recommendedPlan?.fatG ?: 0

    val displayWater: Int
        get() = waterInput.trim().toIntOrNull()?.takeIf { it > 0 } ?: recommendedPlan?.waterGoalMl ?: 0
}

/**
 * User intents for the Goals & Plan Settings sub-screen.
 */
sealed interface GoalsSettingsIntent {
    data class SelectPlan(val goalType: NutritionGoalType) : GoalsSettingsIntent
    data object ToggleCreatine : GoalsSettingsIntent
    data class UpdateCalories(val value: String) : GoalsSettingsIntent
    data class UpdateProtein(val value: String) : GoalsSettingsIntent
    data class UpdateCarbs(val value: String) : GoalsSettingsIntent
    data class UpdateFat(val value: String) : GoalsSettingsIntent
    data class UpdateWater(val value: String) : GoalsSettingsIntent
    data object ResetToRecommended : GoalsSettingsIntent
    data object RequestSave : GoalsSettingsIntent
    data object ConfirmSave : GoalsSettingsIntent
    data object DismissSaveConfirmation : GoalsSettingsIntent
}

/**
 * One-shot effects emitted by [GoalsSettingsViewModel].
 */
sealed interface GoalsSettingsEffect {
    data object Saved : GoalsSettingsEffect
    data object SaveFailed : GoalsSettingsEffect
}
