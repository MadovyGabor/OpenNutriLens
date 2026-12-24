package com.mgdevlab.opennutrilens.features.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateProfileMetricsInput
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateProfileMetricsUseCase
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * MVI ViewModel managing edits to biological sex, age, height, weight, and activity level,
 * with live TDEE recalculation preview and custom-override protection.
 */
class ProfileSettingsViewModel(
    private val profileRepository: ProfileRepository,
    private val tdeeCalculator: TdeeCalculator,
    private val updateProfileMetricsUseCase: UpdateProfileMetricsUseCase,
    clock: Clock = Clock.System,
    timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val today = clock.now().toLocalDateTime(timeZoneProvider()).date

    private val _state = MutableStateFlow(ProfileSettingsState())
    val state: StateFlow<ProfileSettingsState> = _state.asStateFlow()

    private val _effects = Channel<ProfileSettingsEffect>(Channel.BUFFERED)
    val effects: Flow<ProfileSettingsEffect> = _effects.receiveAsFlow()

    init {
        loadCurrentProfile()
    }

    fun onIntent(intent: ProfileSettingsIntent) {
        when (intent) {
            is ProfileSettingsIntent.SelectSex -> updateAndPreview { it.copy(biologicalSex = intent.sex) }
            is ProfileSettingsIntent.UpdateAge -> updateAndPreview {
                it.copy(
                    ageYears = intent.ageYears.coerceIn(
                        OnboardingValidator.MIN_AGE_YEARS,
                        OnboardingValidator.MAX_AGE_YEARS,
                    ),
                )
            }
            is ProfileSettingsIntent.UpdateHeight -> updateAndPreview {
                it.copy(
                    heightCm = intent.heightCm.roundToInt()
                        .toDouble()
                        .coerceIn(OnboardingValidator.MIN_HEIGHT_CM, OnboardingValidator.MAX_HEIGHT_CM),
                )
            }
            is ProfileSettingsIntent.UpdateWeight -> updateAndPreview {
                val rounded = ((intent.weightKg * 10.0).roundToInt() / 10.0)
                    .coerceIn(OnboardingValidator.MIN_WEIGHT_KG, OnboardingValidator.MAX_WEIGHT_KG)
                it.copy(weightKg = rounded)
            }
            is ProfileSettingsIntent.SelectActivityLevel -> updateAndPreview {
                it.copy(activityLevel = intent.activityLevel)
            }
            is ProfileSettingsIntent.ToggleRecalculateGoals -> _state.update {
                it.copy(recalculateGoals = intent.enabled)
            }
            is ProfileSettingsIntent.OpenMetricSheet -> _state.update {
                it.copy(activeRulerMetric = intent.metric)
            }
            ProfileSettingsIntent.DismissMetricSheet -> _state.update {
                it.copy(activeRulerMetric = null)
            }
            ProfileSettingsIntent.RequestSave -> requestSave()
            is ProfileSettingsIntent.ConfirmSave -> {
                _state.update { it.copy(showSaveConfirmation = false) }
                saveProfile(recalculateGoals = intent.recalculateGoals)
            }
            ProfileSettingsIntent.DismissSaveConfirmation -> _state.update {
                it.copy(showSaveConfirmation = false)
            }
        }
    }

    private fun requestSave() {
        val current = _state.value
        if (current.isSaving) return
        if (current.hasChanges && current.previewPlan != null) {
            _state.update { it.copy(showSaveConfirmation = true) }
        } else {
            saveProfile(recalculateGoals = false)
        }
    }

    private fun loadCurrentProfile() {
        viewModelScope.launch {
            combine(
                profileRepository.observeProfile(),
                profileRepository.observeDailyGoal(today),
            ) { profile, goals ->
                profile to goals
            }.collect { (profile, goals) ->
                val sex = profile?.sex ?: BiologicalSex.MALE
                val age = profile?.ageYears ?: 30
                val height = profile?.heightCm ?: 175.0
                val weight = profile?.weightKg ?: 70.0
                val activity = profile?.activityLevel ?: ActivityLevel.MODERATELY_ACTIVE
                val goalType = profile?.goalType ?: NutritionGoalType.MAINTAIN

                _state.update { current ->
                    if (!current.isLoading && current.hasChanges) {
                        current.copy(currentGoals = goals)
                    } else {
                        val preview = tdeeCalculator.calculate(sex, age, height, weight, activity, goalType)
                        current.copy(
                            isLoading = false,
                            biologicalSex = sex,
                            ageYears = age,
                            heightCm = height,
                            weightKg = weight,
                            activityLevel = activity,
                            goalType = goalType,
                            initialSex = sex,
                            initialAgeYears = age,
                            initialHeightCm = height,
                            initialWeightKg = weight,
                            initialActivityLevel = activity,
                            currentGoals = goals,
                            previewPlan = preview,
                            // Protect custom manual macro overrides by defaulting recalculation OFF when active.
                            recalculateGoals = if (current.isLoading) {
                                !(goals?.isCustomOverride ?: false)
                            } else {
                                current.recalculateGoals
                            },
                        )
                    }
                }
            }
        }
    }

    private fun updateAndPreview(transform: (ProfileSettingsState) -> ProfileSettingsState) {
        _state.update { current ->
            val updated = transform(current)
            updated.copy(
                previewPlan = tdeeCalculator.calculate(
                    sex = updated.biologicalSex,
                    ageYears = updated.ageYears,
                    heightCm = updated.heightCm,
                    weightKg = updated.weightKg,
                    activityLevel = updated.activityLevel,
                    goalType = updated.goalType,
                ),
            )
        }
    }

    private fun saveProfile(recalculateGoals: Boolean) {
        val current = _state.value
        if (current.isSaving) return

        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = updateProfileMetricsUseCase(
                UpdateProfileMetricsInput(
                    biologicalSex = current.biologicalSex,
                    ageYears = current.ageYears,
                    heightCm = current.heightCm,
                    weightKg = current.weightKg,
                    activityLevel = current.activityLevel,
                    recalculateDailyGoals = recalculateGoals,
                ),
            )
            when (result) {
                is OperationResult.Success -> {
                    _state.update {
                        it.copy(
                            isSaving = false,
                            initialSex = it.biologicalSex,
                            initialAgeYears = it.ageYears,
                            initialHeightCm = it.heightCm,
                            initialWeightKg = it.weightKg,
                            initialActivityLevel = it.activityLevel,
                        )
                    }
                    _effects.send(ProfileSettingsEffect.Saved)
                }
                is OperationResult.Error -> {
                    _state.update { it.copy(isSaving = false) }
                    _effects.send(ProfileSettingsEffect.SaveFailed)
                }
            }
        }
    }
}
