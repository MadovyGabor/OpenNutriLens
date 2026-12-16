package com.mgdevlab.opennutrilens.features.onboarding.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.presentation.locale.applyAppLocaleImmediately
import com.mgdevlab.opennutrilens.core.presentation.preferences.toUiText
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.features.onboarding.domain.AgeValidationError
import com.mgdevlab.opennutrilens.features.onboarding.domain.CompleteOnboardingInput
import com.mgdevlab.opennutrilens.features.onboarding.domain.CompleteOnboardingUseCase
import com.mgdevlab.opennutrilens.features.onboarding.domain.HeightValidationError
import com.mgdevlab.opennutrilens.features.onboarding.domain.MacroValueValidationError
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.onboarding.domain.WeightValidationError
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.onboarding_error_age_format
import com.mgdevlab.opennutrilens.resources.onboarding_error_age_range
import com.mgdevlab.opennutrilens.resources.onboarding_error_api_key_empty
import com.mgdevlab.opennutrilens.resources.onboarding_error_height_format
import com.mgdevlab.opennutrilens.resources.onboarding_error_height_range
import com.mgdevlab.opennutrilens.resources.onboarding_error_macro_format
import com.mgdevlab.opennutrilens.resources.onboarding_error_macro_positive
import com.mgdevlab.opennutrilens.resources.onboarding_error_save_failed
import com.mgdevlab.opennutrilens.resources.onboarding_error_weight_format
import com.mgdevlab.opennutrilens.resources.onboarding_error_weight_range
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVI ViewModel coordinating the 6-step onboarding flow, live TDEE/macro calculations,
 * inline input validation, and final persistence.
 */
class OnboardingViewModel(
    private val tdeeCalculator: TdeeCalculator,
    private val onboardingValidator: OnboardingValidator,
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val applyLocaleImmediately: (String) -> Unit = ::applyAppLocaleImmediately,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = _state.asStateFlow()

    private val _effects = Channel<OnboardingEffect>(Channel.BUFFERED)
    val effects: Flow<OnboardingEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            appPreferencesRepository.observePreferences()
                .map { it.languageTag }
                .distinctUntilChanged()
                .catch { /* Startup error state is managed by AppViewModel. */ }
                .collect { tag ->
                    _state.update { it.copy(selectedLanguageTag = tag) }
                }
        }
    }

    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.SelectLanguage -> selectLanguage(intent.languageTag)
            is OnboardingIntent.UpdateFirstName -> _state.update { it.copy(firstNameInput = intent.value) }
            is OnboardingIntent.SelectGoal -> _state.update {
                it.copy(selectedGoalType = intent.goalType, isCustomOverride = false)
            }
            is OnboardingIntent.SelectSex -> _state.update {
                it.copy(selectedSex = intent.sex, isCustomOverride = false)
            }
            is OnboardingIntent.UpdateAge -> updateAge(intent.value)
            is OnboardingIntent.UpdateHeight -> updateHeight(intent.value)
            is OnboardingIntent.UpdateWeight -> updateWeight(intent.value)
            is OnboardingIntent.SelectActivityLevel -> _state.update {
                it.copy(selectedActivityLevel = intent.activityLevel, isCustomOverride = false)
            }
            OnboardingIntent.ToggleFineTuning -> _state.update {
                it.copy(isFineTuningExpanded = !it.isFineTuningExpanded)
            }
            is OnboardingIntent.UpdateCustomCalories -> updateCustomField(
                value = intent.value,
                apply = { state, error ->
                    state.copy(
                        isCustomOverride = true,
                        customCaloriesInput = intent.value,
                        customCaloriesError = error,
                    )
                },
            )
            is OnboardingIntent.UpdateCustomProtein -> updateCustomField(
                value = intent.value,
                apply = { state, error ->
                    state.copy(
                        isCustomOverride = true,
                        customProteinInput = intent.value,
                        customProteinError = error,
                    )
                },
            )
            is OnboardingIntent.UpdateCustomCarbs -> updateCustomField(
                value = intent.value,
                apply = { state, error ->
                    state.copy(
                        isCustomOverride = true,
                        customCarbsInput = intent.value,
                        customCarbsError = error,
                    )
                },
            )
            is OnboardingIntent.UpdateCustomFat -> updateCustomField(
                value = intent.value,
                apply = { state, error ->
                    state.copy(
                        isCustomOverride = true,
                        customFatInput = intent.value,
                        customFatError = error,
                    )
                },
            )
            is OnboardingIntent.UpdateCustomWater -> updateCustomField(
                value = intent.value,
                apply = { state, error ->
                    state.copy(
                        isCustomOverride = true,
                        customWaterInput = intent.value,
                        customWaterError = error,
                    )
                },
            )
            OnboardingIntent.ResetCustomMacros -> resetCustomMacros()
            is OnboardingIntent.UpdateApiKey -> _state.update {
                it.copy(apiKeyInput = intent.value, apiKeyError = null)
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

    private fun selectLanguage(languageTag: String?) {
        _state.update { it.copy(selectedLanguageTag = languageTag) }
        if (languageTag != null) {
            applyLocaleImmediately(languageTag)
        }
        viewModelScope.launch {
            when (val result = appPreferencesRepository.setLanguageTag(languageTag)) {
                is OperationResult.Success -> Unit
                is OperationResult.Error -> _effects.send(OnboardingEffect.ShowError(result.error.toUiText()))
            }
        }
    }

    private fun updateAge(value: String) {
        _state.update { current ->
            val showInlineError = value.isNotBlank() || current.ageError != null
            val (_, error) = if (showInlineError) {
                onboardingValidator.validateAge(value)
            } else {
                null to null
            }
            current.copy(
                ageInput = value,
                ageError = error?.toUiText(),
                isCustomOverride = false,
            )
        }
    }

    private fun updateHeight(value: String) {
        _state.update { current ->
            val showInlineError = value.isNotBlank() || current.heightError != null
            val (_, error) = if (showInlineError) {
                onboardingValidator.validateHeight(value)
            } else {
                null to null
            }
            current.copy(
                heightInput = value,
                heightError = error?.toUiText(),
                isCustomOverride = false,
            )
        }
    }

    private fun updateWeight(value: String) {
        _state.update { current ->
            val showInlineError = value.isNotBlank() || current.weightError != null
            val (_, error) = if (showInlineError) {
                onboardingValidator.validateWeight(value)
            } else {
                null to null
            }
            current.copy(
                weightInput = value,
                weightError = error?.toUiText(),
                isCustomOverride = false,
            )
        }
    }

    private inline fun updateCustomField(
        value: String,
        crossinline apply: (OnboardingState, UiText?) -> OnboardingState,
    ) {
        val (_, error) = onboardingValidator.validatePositiveMacro(value)
        _state.update { current ->
            apply(current, error?.toUiText())
        }
    }

    private fun resetCustomMacros() {
        _state.update { current ->
            val plan = current.calculatedPlan ?: return@update current
            current.withRecommendedPlan(plan)
        }
    }

    private fun handleNextStep() {
        val current = _state.value
        if (current.isSubmitting) return

        when (current.currentStep) {
            OnboardingStep.LANGUAGE -> _state.update {
                it.copy(currentStep = OnboardingStep.GOAL)
            }

            OnboardingStep.GOAL -> _state.update {
                it.copy(currentStep = OnboardingStep.BODY_METRICS)
            }

            OnboardingStep.BODY_METRICS -> {
                val validation = onboardingValidator.validateBodyMetrics(
                    ageInput = current.ageInput,
                    heightInput = current.heightInput,
                    weightInput = current.weightInput,
                )
                if (!validation.isValid) {
                    _state.update {
                        it.copy(
                            ageError = validation.ageError?.toUiText(),
                            heightError = validation.heightError?.toUiText(),
                            weightError = validation.weightError?.toUiText(),
                        )
                    }
                    return
                }
                _state.update {
                    it.copy(
                        ageError = null,
                        heightError = null,
                        weightError = null,
                        currentStep = OnboardingStep.ACTIVITY,
                    )
                }
            }

            OnboardingStep.ACTIVITY -> {
                val validation = onboardingValidator.validateBodyMetrics(
                    ageInput = current.ageInput,
                    heightInput = current.heightInput,
                    weightInput = current.weightInput,
                )
                val age = validation.ageYears
                val height = validation.heightCm
                val weight = validation.weightKg
                if (age == null || height == null || weight == null) {
                    _state.update {
                        it.copy(
                            currentStep = OnboardingStep.BODY_METRICS,
                            ageError = validation.ageError?.toUiText(),
                            heightError = validation.heightError?.toUiText(),
                            weightError = validation.weightError?.toUiText(),
                        )
                    }
                    return
                }
                val plan = tdeeCalculator.calculate(
                    sex = current.selectedSex,
                    ageYears = age,
                    heightCm = height,
                    weightKg = weight,
                    activityLevel = current.selectedActivityLevel,
                    goalType = current.selectedGoalType,
                )
                _state.update { state ->
                    val updated = if (!state.isCustomOverride) {
                        state.withRecommendedPlan(plan)
                    } else {
                        state.copy(calculatedPlan = plan)
                    }
                    updated.copy(currentStep = OnboardingStep.PLAN_SUMMARY)
                }
            }

            OnboardingStep.PLAN_SUMMARY -> {
                if (current.isCustomOverride) {
                    val customValidation = onboardingValidator.validateCustomPlan(
                        caloriesInput = current.customCaloriesInput,
                        proteinInput = current.customProteinInput,
                        carbsInput = current.customCarbsInput,
                        fatInput = current.customFatInput,
                        waterInput = current.customWaterInput,
                    )
                    if (!customValidation.isValid) {
                        _state.update {
                            it.copy(
                                isFineTuningExpanded = true,
                                customCaloriesError = customValidation.caloriesError?.toUiText(),
                                customProteinError = customValidation.proteinError?.toUiText(),
                                customCarbsError = customValidation.carbsError?.toUiText(),
                                customFatError = customValidation.fatError?.toUiText(),
                                customWaterError = customValidation.waterError?.toUiText(),
                            )
                        }
                        return
                    }
                }
                _state.update { it.copy(currentStep = OnboardingStep.API_KEY) }
            }

            OnboardingStep.API_KEY -> Unit
        }
    }

    private fun handlePreviousStep() {
        val current = _state.value
        if (current.isSubmitting) return
        val previous = when (current.currentStep) {
            OnboardingStep.LANGUAGE -> OnboardingStep.LANGUAGE
            OnboardingStep.GOAL -> OnboardingStep.LANGUAGE
            OnboardingStep.BODY_METRICS -> OnboardingStep.GOAL
            OnboardingStep.ACTIVITY -> OnboardingStep.BODY_METRICS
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
        val metrics = onboardingValidator.validateBodyMetrics(
            ageInput = current.ageInput,
            heightInput = current.heightInput,
            weightInput = current.weightInput,
        )
        val age = metrics.ageYears
        val height = metrics.heightCm
        val weight = metrics.weightKg
        if (age == null || height == null || weight == null) {
            _state.update {
                it.copy(
                    currentStep = OnboardingStep.BODY_METRICS,
                    ageError = metrics.ageError?.toUiText(),
                    heightError = metrics.heightError?.toUiText(),
                    weightError = metrics.weightError?.toUiText(),
                )
            }
            return
        }

        val plan = current.calculatedPlan ?: tdeeCalculator.calculate(
            sex = current.selectedSex,
            ageYears = age,
            heightCm = height,
            weightKg = weight,
            activityLevel = current.selectedActivityLevel,
            goalType = current.selectedGoalType,
        )

        val caloriesKcal: Int
        val proteinG: Int
        val carbsG: Int
        val fatG: Int
        val waterGoalMl: Int

        if (current.isCustomOverride) {
            val custom = onboardingValidator.validateCustomPlan(
                caloriesInput = current.customCaloriesInput,
                proteinInput = current.customProteinInput,
                carbsInput = current.customCarbsInput,
                fatInput = current.customFatInput,
                waterInput = current.customWaterInput,
            )
            if (!custom.isValid) {
                _state.update {
                    it.copy(
                        currentStep = OnboardingStep.PLAN_SUMMARY,
                        isFineTuningExpanded = true,
                        customCaloriesError = custom.caloriesError?.toUiText(),
                        customProteinError = custom.proteinError?.toUiText(),
                        customCarbsError = custom.carbsError?.toUiText(),
                        customFatError = custom.fatError?.toUiText(),
                        customWaterError = custom.waterError?.toUiText(),
                    )
                }
                return
            }
            caloriesKcal = custom.caloriesKcal!!
            proteinG = custom.proteinG!!
            carbsG = custom.carbsG!!
            fatG = custom.fatG!!
            waterGoalMl = custom.waterGoalMl!!
        } else {
            caloriesKcal = plan.caloriesKcal
            proteinG = plan.proteinG
            carbsG = plan.carbsG
            fatG = plan.fatG
            waterGoalMl = plan.waterGoalMl
        }

        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true) }
            val result = try {
                completeOnboardingUseCase(
                    CompleteOnboardingInput(
                        firstName = current.firstNameInput,
                        sex = current.selectedSex,
                        ageYears = age,
                        heightCm = height,
                        weightKg = weight,
                        activityLevel = current.selectedActivityLevel,
                        goalType = current.selectedGoalType,
                        caloriesKcal = caloriesKcal,
                        proteinG = proteinG,
                        carbsG = carbsG,
                        fatG = fatG,
                        waterGoalMl = waterGoalMl,
                        isCustomOverride = current.isCustomOverride,
                        geminiApiKey = geminiApiKey,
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

    private fun OnboardingState.withRecommendedPlan(plan: NutritionPlan): OnboardingState = copy(
        calculatedPlan = plan,
        isCustomOverride = false,
        customCaloriesInput = plan.caloriesKcal.toString(),
        customProteinInput = plan.proteinG.toString(),
        customCarbsInput = plan.carbsG.toString(),
        customFatInput = plan.fatG.toString(),
        customWaterInput = plan.waterGoalMl.toString(),
        customCaloriesError = null,
        customProteinError = null,
        customCarbsError = null,
        customFatError = null,
        customWaterError = null,
    )
}

private fun AgeValidationError.toUiText(): UiText = when (this) {
    AgeValidationError.INVALID_FORMAT -> UiText.StringRes(Res.string.onboarding_error_age_format)
    AgeValidationError.OUT_OF_RANGE -> UiText.StringRes(Res.string.onboarding_error_age_range)
}

private fun HeightValidationError.toUiText(): UiText = when (this) {
    HeightValidationError.INVALID_FORMAT -> UiText.StringRes(Res.string.onboarding_error_height_format)
    HeightValidationError.OUT_OF_RANGE -> UiText.StringRes(Res.string.onboarding_error_height_range)
}

private fun WeightValidationError.toUiText(): UiText = when (this) {
    WeightValidationError.INVALID_FORMAT -> UiText.StringRes(Res.string.onboarding_error_weight_format)
    WeightValidationError.OUT_OF_RANGE -> UiText.StringRes(Res.string.onboarding_error_weight_range)
}

private fun MacroValueValidationError.toUiText(): UiText = when (this) {
    MacroValueValidationError.INVALID_FORMAT -> UiText.StringRes(Res.string.onboarding_error_macro_format)
    MacroValueValidationError.MUST_BE_POSITIVE -> UiText.StringRes(Res.string.onboarding_error_macro_positive)
}
