package com.mgdevlab.opennutrilens.features.settings.di

import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.settings.data.KtorGeminiKeyValidator
import com.mgdevlab.opennutrilens.features.settings.data.KtorGeminiModelCatalogFetcher
import com.mgdevlab.opennutrilens.features.settings.data.LocalGeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyValidator
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelCatalogFetcher
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateDailyGoalsUseCase
import com.mgdevlab.opennutrilens.features.settings.domain.UpdateProfileMetricsUseCase
import com.mgdevlab.opennutrilens.features.settings.presentation.AiSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.DrinkContainersSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.GoalsSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.HealthConnectSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.ProfileSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.SettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.WearSettingsViewModel
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val settingsModule: Module = module {
    single<GeminiKeyRepository> { LocalGeminiKeyRepository(get()) }
    single<GeminiKeyValidator> { KtorGeminiKeyValidator(get()) }
    single<GeminiModelCatalogFetcher> {
        KtorGeminiModelCatalogFetcher(
            httpClient = get(),
            json = get(),
        )
    }

    factory {
        UpdateProfileMetricsUseCase(
            profileRepository = get(),
            tdeeCalculator = get(),
            onboardingValidator = get(),
            healthConnectSyncGateway = get(),
        )
    }
    factory {
        UpdateDailyGoalsUseCase(
            profileRepository = get(),
            onboardingValidator = get(),
        )
    }

    viewModel {
        SettingsViewModel(
            profileRepository = get(),
            appPreferencesRepository = get(),
            geminiKeyRepository = get(),
            drinkContainerRepository = get(),
            wearSyncStatus = get<PhoneWearSyncCoordinator>().status,
            healthConnectSyncStatus = get<HealthConnectSyncGateway>().status,
        )
    }
    viewModel {
        HealthConnectSettingsViewModel(
            appPreferencesRepository = get(),
            healthConnectBridge = get(),
            healthConnectSyncGateway = get(),
            removeImportedHealthConnectDataUseCase = get(),
        )
    }
    viewModel {
        DrinkContainersSettingsViewModel(
            drinkContainerRepository = get(),
            appPreferencesRepository = get(),
            saveDrinkContainerUseCase = get(),
        )
    }
    viewModel {
        WearSettingsViewModel(
            appPreferencesRepository = get(),
            phoneWearSyncCoordinator = get(),
        )
    }
    viewModel {
        ProfileSettingsViewModel(
            profileRepository = get(),
            tdeeCalculator = get(),
            updateProfileMetricsUseCase = get(),
        )
    }
    viewModel {
        GoalsSettingsViewModel(
            profileRepository = get(),
            tdeeCalculator = get(),
            onboardingValidator = get(),
            updateDailyGoalsUseCase = get(),
        )
    }
    viewModel {
        AiSettingsViewModel(
            geminiKeyRepository = get(),
            geminiKeyValidator = get(),
            geminiModelCatalogFetcher = get(),
            appPreferencesRepository = get(),
        )
    }
}
