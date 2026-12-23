package com.mgdevlab.opennutrilens.features.onboarding.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.features.onboarding.domain.CompleteOnboardingInput
import com.mgdevlab.opennutrilens.features.onboarding.domain.CompleteOnboardingUseCase
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.onboarding_error_api_key_empty
import com.mgdevlab.opennutrilens.resources.onboarding_error_save_failed
import kotlin.math.roundToInt
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI ViewModel coordinating the 9-step onboarding flow, TDEE/macro calculation,
 * and final persistence.
 */
class OnboardingViewModel(
    private val tdeeCalculator: TdeeCalculator,
    private val onboardingValidator: OnboardingValidator,
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    private val _effects = Channel<OnboardingEffect>(Channel.BUFFERED)
    val effects: Flow<OnboardingEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.SelectGoal -> _state.update {
                it.copy(
                    selectedGoalType = intent.goalType,
                    isTakingCreatine = if (supportsCreatine(intent.goalType)) {
                        it.isTakingCreatine
                    } else {
                        false
                    },
                )
            }
            is OnboardingIntent.SelectSex -> _state.update { it.copy(selectedSex = intent.sex) }
            is OnboardingIntent.UpdateAge -> updateAge(intent.ageYears)
            is OnboardingIntent.UpdateHeight -> updateHeight(intent.heightCm)
            is OnboardingIntent.UpdateWeight -> updateWeight(intent.weightKg)
            is OnboardingIntent.SelectActivityLevel -> _state.update {
                it.copy(selectedActivityLevel = intent.activityLevel)
            }
            OnboardingIntent.ToggleCreatine -> toggleCreatine()
            OnboardingIntent.ToggleApiGuide -> _state.update {
                it.copy(isApiGuideExpanded = !it.isApiGuideExpanded)
            }
            is OnboardingIntent.UpdateApiKey -> _state.update {
                it.copy(
                    apiKeyInput = intent.value.replace("\n", "").replace("\r", ""),
                    apiKeyError = null,
                )
            }
            OnboardingIntent.ToggleApiKeyVisibility -> _state.update {
                it.copy(isApiKeyVisible = !it.isApiKeyVisible)
            }
            OnboardingIntent.NextStep -> handleNextStep()
            OnboardingIntent.PreviousStep -> handlePreviousStep()
            OnboardingIntent.CompleteWithApiKey -> handleCompleteWithApiKey()
            OnboardingIntent.SkipApiKey -> handleSkipApiKey()
        }
    }

    private fun toggleCreatine() {
        _state.update { current ->
            if (!supportsCreatine(current.selectedGoalType)) {
                current.copy(isTakingCreatine = false)
            } else {
                val updated = current.copy(isTakingCreatine = !current.isTakingCreatine)
                if (updated.calculatedPlan != null) {
                    updated.copy(calculatedPlan = calculatePlan(updated))
                } else {
                    updated
                }
            }
        }
    }

    private fun updateAge(ageYears: Int) {
        val clamped = ageYears.coerceIn(
            OnboardingValidator.MIN_AGE_YEARS,
            OnboardingValidator.MAX_AGE_YEARS,
        )
        _state.update { it.copy(ageYears = clamped) }
    }

    private fun updateHeight(heightCm: Int) {
        val clamped = heightCm.coerceIn(
            OnboardingValidator.MIN_HEIGHT_CM.toInt(),
            OnboardingValidator.MAX_HEIGHT_CM.toInt(),
        )
        _state.update { it.copy(heightCm = clamped) }
    }

    private fun updateWeight(weightKg: Double) {
        if (!weightKg.isFinite()) return
        val clamped = weightKg.coerceIn(
            OnboardingValidator.MIN_WEIGHT_KG,
            OnboardingValidator.MAX_WEIGHT_KG,
        )
        val rounded = (clamped * 10.0).roundToInt() / 10.0
        _state.update { it.copy(weightKg = rounded) }
    }

    private fun handleNextStep() {
        val current = _state.value
        if (current.isSubmitting) return

        when (current.currentStep) {
            OnboardingStep.WELCOME -> _state.update { it.copy(currentStep = OnboardingStep.GOAL) }
            OnboardingStep.GOAL -> _state.update { it.copy(currentStep = OnboardingStep.GENDER) }
            OnboardingStep.GENDER -> _state.update { it.copy(currentStep = OnboardingStep.AGE) }
            OnboardingStep.AGE -> _state.update { it.copy(currentStep = OnboardingStep.HEIGHT) }
            OnboardingStep.HEIGHT -> _state.update { it.copy(currentStep = OnboardingStep.WEIGHT) }
            OnboardingStep.WEIGHT -> _state.update { it.copy(currentStep = OnboardingStep.ACTIVITY) }
            OnboardingStep.ACTIVITY -> {
                val plan = calculatePlan(current)
                _state.update {
                    it.copy(
                        calculatedPlan = plan,
                        currentStep = OnboardingStep.PLAN_SUMMARY,
                    )
                }
            }
            OnboardingStep.PLAN_SUMMARY -> _state.update { it.copy(currentStep = OnboardingStep.API_KEY) }
            OnboardingStep.API_KEY -> Unit
        }
    }

    private fun handlePreviousStep() {
        val current = _state.value
        if (current.isSubmitting) return

        val previous = when (current.currentStep) {
            OnboardingStep.WELCOME -> OnboardingStep.WELCOME
            OnboardingStep.GOAL -> OnboardingStep.WELCOME
            OnboardingStep.GENDER -> OnboardingStep.GOAL
            OnboardingStep.AGE -> OnboardingStep.GENDER
            OnboardingStep.HEIGHT -> OnboardingStep.AGE
            OnboardingStep.WEIGHT -> OnboardingStep.HEIGHT
            OnboardingStep.ACTIVITY -> OnboardingStep.WEIGHT
            OnboardingStep.PLAN_SUMMARY -> OnboardingStep.ACTIVITY
            OnboardingStep.API_KEY -> OnboardingStep.PLAN_SUMMARY
        }
        _state.update { it.copy(currentStep = previous, apiKeyError = null) }
    }

    private fun handleCompleteWithApiKey() {
        val current = _state.value
        if (current.isSubmitting) return
        val trimmedKey = current.apiKeyInput.trim()
        if (trimmedKey.isEmpty()) {
            _state.update {
                it.copy(apiKeyError = UiText.StringRes(Res.string.onboarding_error_api_key_empty))
            }
            return
        }
        submitOnboarding(geminiApiKey = trimmedKey)
    }

    private fun handleSkipApiKey() {
        if (_state.value.isSubmitting) return
        _state.update { it.copy(apiKeyError = null) }
        submitOnboarding(geminiApiKey = null)
    }

    private fun submitOnboarding(geminiApiKey: String?) {
        val current = _state.value
        val age = current.ageYears.coerceIn(
            OnboardingValidator.MIN_AGE_YEARS,
            OnboardingValidator.MAX_AGE_YEARS,
        )
        val height = current.heightCm.toDouble().coerceIn(
            OnboardingValidator.MIN_HEIGHT_CM,
            OnboardingValidator.MAX_HEIGHT_CM,
        )
        val safeWeight = if (current.weightKg.isFinite()) {
            current.weightKg
        } else {
            OnboardingState.DEFAULT_WEIGHT_KG
        }
        val weight = ((safeWeight.coerceIn(
            OnboardingValidator.MIN_WEIGHT_KG,
            OnboardingValidator.MAX_WEIGHT_KG,
        ) * 10.0).roundToInt()) / 10.0

        if (!onboardingValidator.isValidBodyMetrics(ageYears = age, heightCm = height, weightKg = weight)) {
            return
        }

        val basePlan = tdeeCalculator.calculate(
            sex = current.selectedSex,
            ageYears = age,
            heightCm = height,
            weightKg = weight,
            activityLevel = current.selectedActivityLevel,
            goalType = current.selectedGoalType,
        )
        val bonusWaterMl = if (current.isTakingCreatine && supportsCreatine(current.selectedGoalType)) {
            CREATINE_WATER_BONUS_ML
        } else {
            0
        }
        val plan = basePlan.copy(waterGoalMl = basePlan.waterGoalMl + bonusWaterMl)

        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val result = try {
                completeOnboardingUseCase(
                    CompleteOnboardingInput(
                        firstName = null,
                        sex = current.selectedSex,
                        ageYears = age,
                        heightCm = height,
                        weightKg = weight,
                        activityLevel = current.selectedActivityLevel,
                        goalType = current.selectedGoalType,
                        caloriesKcal = plan.caloriesKcal,
                        proteinG = plan.proteinG,
                        carbsG = plan.carbsG,
                        fatG = plan.fatG,
                        waterGoalMl = plan.waterGoalMl,
                        isCustomOverride = false,
                        geminiApiKey = geminiApiKey,
                        isTakingCreatine = current.isTakingCreatine && supportsCreatine(current.selectedGoalType),
                    ),
                )
            } finally {
                _state.update { it.copy(isSubmitting = false) }
            }

            when (result) {
                is OperationResult.Success -> _effects.send(OnboardingEffect.OnboardingCompleted)
                is OperationResult.Error -> _effects.send(
                    OnboardingEffect.ShowError(UiText.StringRes(Res.string.onboarding_error_save_failed)),
                )
            }
        }
    }

    private fun calculatePlan(state: OnboardingState): NutritionPlan {
        val basePlan = tdeeCalculator.calculate(
            sex = state.selectedSex,
            ageYears = state.ageYears.coerceIn(
                OnboardingValidator.MIN_AGE_YEARS,
                OnboardingValidator.MAX_AGE_YEARS,
            ),
            heightCm = state.heightCm.toDouble().coerceIn(
                OnboardingValidator.MIN_HEIGHT_CM,
                OnboardingValidator.MAX_HEIGHT_CM,
            ),
            weightKg = state.weightKg.coerceIn(
                OnboardingValidator.MIN_WEIGHT_KG,
                OnboardingValidator.MAX_WEIGHT_KG,
            ),
            activityLevel = state.selectedActivityLevel,
            goalType = state.selectedGoalType,
        )
        val bonusWaterMl = if (state.isTakingCreatine && supportsCreatine(state.selectedGoalType)) {
            CREATINE_WATER_BONUS_ML
        } else {
            0
        }
        return basePlan.copy(waterGoalMl = basePlan.waterGoalMl + bonusWaterMl)
    }

    private fun supportsCreatine(goalType: NutritionGoalType): Boolean =
        goalType == NutritionGoalType.GAIN_MUSCLE || goalType == NutritionGoalType.BODY_RECOMP

    private companion object {
        const val CREATINE_WATER_BONUS_ML = 500
    }
}
