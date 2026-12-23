package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType

/**
 * Which body metric is currently open in the tactile ruler bottom sheet.
 */
enum class ProfileMetricSheet {
    AGE,
    HEIGHT,
    WEIGHT,
}

/**
 * UI state for the Profile & Body Metrics Settings sub-screen.
 */
data class ProfileSettingsState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val biologicalSex: BiologicalSex = BiologicalSex.MALE,
    val ageYears: Int = 30,
    val heightCm: Double = 175.0,
    val weightKg: Double = 70.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val goalType: NutritionGoalType = NutritionGoalType.MAINTAIN,
    val initialSex: BiologicalSex = BiologicalSex.MALE,
    val initialAgeYears: Int = 30,
    val initialHeightCm: Double = 175.0,
    val initialWeightKg: Double = 70.0,
    val initialActivityLevel: ActivityLevel = ActivityLevel.MODERATELY_ACTIVE,
    val currentGoals: DailyGoals? = null,
    val previewPlan: NutritionPlan? = null,
    val recalculateGoals: Boolean = true,
    val showSaveConfirmation: Boolean = false,
    val activeRulerMetric: ProfileMetricSheet? = null,
) {
    val hasChanges: Boolean
        get() = biologicalSex != initialSex ||
            ageYears != initialAgeYears ||
            heightCm != initialHeightCm ||
            weightKg != initialWeightKg ||
            activityLevel != initialActivityLevel
}

/**
 * User intents for the Profile & Body Metrics Settings sub-screen.
 */
sealed interface ProfileSettingsIntent {
    data class SelectSex(val sex: BiologicalSex) : ProfileSettingsIntent
    data class UpdateAge(val ageYears: Int) : ProfileSettingsIntent
    data class UpdateHeight(val heightCm: Double) : ProfileSettingsIntent
    data class UpdateWeight(val weightKg: Double) : ProfileSettingsIntent
    data class SelectActivityLevel(val activityLevel: ActivityLevel) : ProfileSettingsIntent
    data class ToggleRecalculateGoals(val enabled: Boolean) : ProfileSettingsIntent
    data class OpenMetricSheet(val metric: ProfileMetricSheet) : ProfileSettingsIntent
    data object DismissMetricSheet : ProfileSettingsIntent
    data object RequestSave : ProfileSettingsIntent
    data class ConfirmSave(val recalculateGoals: Boolean) : ProfileSettingsIntent
    data object DismissSaveConfirmation : ProfileSettingsIntent
}

/**
 * One-shot effects emitted by [ProfileSettingsViewModel].
 */
sealed interface ProfileSettingsEffect {
    data object Saved : ProfileSettingsEffect
    data object SaveFailed : ProfileSettingsEffect
}
