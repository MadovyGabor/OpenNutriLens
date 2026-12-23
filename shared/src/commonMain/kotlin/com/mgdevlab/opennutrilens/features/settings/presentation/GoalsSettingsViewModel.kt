package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.onboarding.domain.NutritionPlan
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateDailyGoalsInput
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateDailyGoalsUseCase
import kotlin.time.Clock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * MVI ViewModel managing the 4 plan cards and optional manual daily macro/hydration overrides,
 * saving new targets effective from `today` without altering past Statistics history.
 */
class GoalsSettingsViewModel(
    private val profileRepository: ProfileRepository,
    private val tdeeCalculator: TdeeCalculator,
    private val onboardingValidator: OnboardingValidator,
    private val updateDailyGoalsUseCase: UpdateDailyGoalsUseCase,
    clock: Clock = Clock.System,
    timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val today = clock.now().toLocalDateTime(timeZoneProvider()).date

    private val _state = MutableStateFlow(GoalsSettingsState())
    val state: StateFlow<GoalsSettingsState> = _state.asStateFlow()

    private val _effects = Channel<GoalsSettingsEffect>(Channel.BUFFERED)
    val effects: Flow<GoalsSettingsEffect> = _effects.receiveAsFlow()

    init {
        loadCurrentGoals()
    }

    fun onIntent(intent: GoalsSettingsIntent) {
        when (intent) {
            is GoalsSettingsIntent.SelectPlan -> selectPlan(intent.goalType)
            GoalsSettingsIntent.ToggleCreatine -> toggleCreatine()
            is GoalsSettingsIntent.UpdateCalories -> _state.update {
                it.copy(
                    caloriesInput = filterDigits(intent.value),
                    caloriesError = null,
                    isCustomOverride = true,
                )
            }
            is GoalsSettingsIntent.UpdateProtein -> _state.update {
                it.copy(
                    proteinInput = filterDigits(intent.value),
                    proteinError = null,
                    isCustomOverride = true,
                )
            }
            is GoalsSettingsIntent.UpdateCarbs -> _state.update {
                it.copy(
                    carbsInput = filterDigits(intent.value),
                    carbsError = null,
                    isCustomOverride = true,
                )
            }
            is GoalsSettingsIntent.UpdateFat -> _state.update {
                it.copy(
                    fatInput = filterDigits(intent.value),
                    fatError = null,
                    isCustomOverride = true,
                )
            }
            is GoalsSettingsIntent.UpdateWater -> _state.update {
                it.copy(
                    waterInput = filterDigits(intent.value),
                    waterError = null,
                    isCustomOverride = true,
                )
            }
            GoalsSettingsIntent.ResetToRecommended -> selectPlan(_state.value.selectedGoalType)
            GoalsSettingsIntent.RequestSave -> requestSave()
            GoalsSettingsIntent.ConfirmSave -> confirmSave()
            GoalsSettingsIntent.DismissSaveConfirmation -> _state.update {
                it.copy(showSaveConfirmation = false, pendingValidatedGoals = null)
            }
        }
    }

    private fun loadCurrentGoals() {
        viewModelScope.launch {
            val profile = profileRepository.observeProfile().firstOrNull()
            val goals = profileRepository.observeDailyGoal(today).firstOrNull()
            val goalType = profile?.goalType ?: NutritionGoalType.MAINTAIN
            val isTakingCreatine = (profile?.isTakingCreatine ?: false) && supportsCreatine(goalType)
            val recommended = calculatePlan(profile, goalType, isTakingCreatine)

            _state.value = GoalsSettingsState(
                isLoading = false,
                profile = profile,
                initialGoals = goals,
                initialGoalType = goalType,
                selectedGoalType = goalType,
                recommendedPlan = recommended,
                caloriesInput = (goals?.caloriesKcal ?: recommended.caloriesKcal).toString(),
                proteinInput = (goals?.proteinG ?: recommended.proteinG).toString(),
                carbsInput = (goals?.carbsG ?: recommended.carbsG).toString(),
                fatInput = (goals?.fatG ?: recommended.fatG).toString(),
                waterInput = (goals?.waterGoalMl ?: recommended.waterGoalMl).toString(),
                isCustomOverride = goals?.isCustomOverride ?: false,
                isTakingCreatine = isTakingCreatine,
                initialIsTakingCreatine = isTakingCreatine,
            )
        }
    }

    private fun selectPlan(goalType: NutritionGoalType) {
        _state.update { current ->
            val nextCreatine = if (supportsCreatine(goalType)) current.isTakingCreatine else false
            val plan = calculatePlan(current.profile, goalType, nextCreatine)
            current.copy(
                selectedGoalType = goalType,
                isTakingCreatine = nextCreatine,
                recommendedPlan = plan,
                caloriesInput = plan.caloriesKcal.toString(),
                proteinInput = plan.proteinG.toString(),
                carbsInput = plan.carbsG.toString(),
                fatInput = plan.fatG.toString(),
                waterInput = plan.waterGoalMl.toString(),
                caloriesError = null,
                proteinError = null,
                carbsError = null,
                fatError = null,
                waterError = null,
                isCustomOverride = false,
            )
        }
    }

    private fun toggleCreatine() {
        _state.update { current ->
            if (!supportsCreatine(current.selectedGoalType)) return@update current
            val nextCreatine = !current.isTakingCreatine
            val nextPlan = calculatePlan(current.profile, current.selectedGoalType, nextCreatine)
            val currentWater = current.waterInput.trim().toIntOrNull()
            val updatedWater = if (currentWater != null) {
                val delta = if (nextCreatine) CREATINE_WATER_BONUS_ML else -CREATINE_WATER_BONUS_ML
                maxOf(currentWater + delta, MIN_WATER_GOAL_ML)
            } else {
                nextPlan.waterGoalMl
            }
            current.copy(
                isTakingCreatine = nextCreatine,
                recommendedPlan = nextPlan,
                waterInput = updatedWater.toString(),
                waterError = null,
            )
        }
    }

    private fun requestSave() {
        val current = _state.value
        if (current.isSaving) return

        val validation = onboardingValidator.validateCustomPlan(
            caloriesInput = current.caloriesInput,
            proteinInput = current.proteinInput,
            carbsInput = current.carbsInput,
            fatInput = current.fatInput,
            waterInput = current.waterInput,
        )
        if (!validation.isValid) {
            _state.update {
                it.copy(
                    caloriesError = validation.caloriesError,
                    proteinError = validation.proteinError,
                    carbsError = validation.carbsError,
                    fatError = validation.fatError,
                    waterError = validation.waterError,
                )
            }
            return
        }

        val candidate = DailyGoals(
            effectiveFromDate = today,
            caloriesKcal = validation.caloriesKcal!!,
            proteinG = validation.proteinG!!,
            carbsG = validation.carbsG!!,
            fatG = validation.fatG!!,
            waterGoalMl = validation.waterGoalMl!!,
            isCustomOverride = current.isCustomOverride,
            updatedAtEpochMs = 0L,
        )

        val initial = current.initialGoals
        val hasChanged = initial == null ||
            current.selectedGoalType != current.initialGoalType ||
            current.isTakingCreatine != current.initialIsTakingCreatine ||
            initial.caloriesKcal != candidate.caloriesKcal ||
            initial.proteinG != candidate.proteinG ||
            initial.carbsG != candidate.carbsG ||
            initial.fatG != candidate.fatG ||
            initial.waterGoalMl != candidate.waterGoalMl ||
            initial.isCustomOverride != candidate.isCustomOverride

        if (hasChanged) {
            _state.update {
                it.copy(
                    showSaveConfirmation = true,
                    pendingValidatedGoals = candidate,
                )
            }
        } else {
            persistGoals(candidate, current.selectedGoalType, current.isTakingCreatine)
        }
    }

    private fun confirmSave() {
        val current = _state.value
        val candidate = current.pendingValidatedGoals ?: return
        _state.update { it.copy(showSaveConfirmation = false, pendingValidatedGoals = null) }
        persistGoals(candidate, current.selectedGoalType, current.isTakingCreatine)
    }

    private fun persistGoals(
        goals: DailyGoals,
        goalType: NutritionGoalType,
        isTakingCreatine: Boolean,
    ) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = updateDailyGoalsUseCase(
                UpdateDailyGoalsInput(
                    caloriesKcal = goals.caloriesKcal,
                    proteinG = goals.proteinG,
                    carbsG = goals.carbsG,
                    fatG = goals.fatG,
                    waterGoalMl = goals.waterGoalMl ?: _state.value.displayWater,
                    isCustomOverride = goals.isCustomOverride,
                    updatedGoalType = goalType,
                    isTakingCreatine = isTakingCreatine,
                ),
            )
            when (result) {
                is OperationResult.Success -> {
                    _state.update {
                        it.copy(
                            isSaving = false,
                            initialGoals = goals,
                            initialGoalType = goalType,
                            initialIsTakingCreatine = isTakingCreatine,
                        )
                    }
                    _effects.send(GoalsSettingsEffect.Saved)
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(isSaving = false) }
                    _effects.send(GoalsSettingsEffect.SaveFailed)
                }
            }
        }
    }

    private fun calculatePlan(
        profile: UserProfile?,
        goalType: NutritionGoalType,
        isTakingCreatine: Boolean,
    ): NutritionPlan {
        val basePlan = tdeeCalculator.calculate(
            sex = profile?.sex ?: BiologicalSex.MALE,
            ageYears = profile?.ageYears ?: 30,
            heightCm = profile?.heightCm ?: 175.0,
            weightKg = profile?.weightKg ?: 70.0,
            activityLevel = profile?.activityLevel ?: ActivityLevel.MODERATELY_ACTIVE,
            goalType = goalType,
        )
        val bonusWaterMl = if (isTakingCreatine && supportsCreatine(goalType)) {
            CREATINE_WATER_BONUS_ML
        } else {
            0
        }
        return basePlan.copy(waterGoalMl = basePlan.waterGoalMl + bonusWaterMl)
    }

    private fun supportsCreatine(goalType: NutritionGoalType): Boolean =
        goalType == NutritionGoalType.GAIN_MUSCLE || goalType == NutritionGoalType.BODY_RECOMP

    private fun filterDigits(raw: String): String = raw.filter { it.isDigit() }.take(5)

    private companion object {
        const val CREATINE_WATER_BONUS_ML = 500
        const val MIN_WATER_GOAL_ML = 500
    }
}
