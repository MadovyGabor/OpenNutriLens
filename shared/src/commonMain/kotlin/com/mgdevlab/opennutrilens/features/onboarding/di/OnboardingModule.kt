package com.mgdevlab.opennutrilens.features.onboarding.di

import com.mgdevlab.opennutrilens.core.presentation.DashboardPlaceholderViewModel
import com.mgdevlab.opennutrilens.features.onboarding.domain.CompleteOnboardingUseCase
import com.mgdevlab.opennutrilens.features.onboarding.domain.OnboardingValidator
import com.mgdevlab.opennutrilens.features.onboarding.domain.TdeeCalculator
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val onboardingModule: Module = module {
    factoryOf(::TdeeCalculator)
    factoryOf(::OnboardingValidator)
    factory {
        CompleteOnboardingUseCase(
            profileRepository = get(),
            appPreferencesRepository = get(),
            secureKeyStore = get(),
        )
    }
    viewModel {
        OnboardingViewModel(
            tdeeCalculator = get(),
            onboardingValidator = get(),
            completeOnboardingUseCase = get(),
            appPreferencesRepository = get(),
        )
    }
    viewModel {
        DashboardPlaceholderViewModel(
            profileRepository = get(),
        )
    }
}
