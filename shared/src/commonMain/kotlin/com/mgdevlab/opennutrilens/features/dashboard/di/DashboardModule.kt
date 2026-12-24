package com.mgdevlab.opennutrilens.features.dashboard.di

import com.mgdevlab.opennutrilens.features.backup.domain.ObserveBackupBannerStateUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.AdjustWaterIntakeUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveDashboardUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ObserveWeekStripUseCase
import com.mgdevlab.opennutrilens.features.dashboard.domain.ScaleMealGramsUseCase
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardViewModel
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val dashboardModule: Module = module {
    factoryOf(::ObserveDashboardUseCase)
    factoryOf(::ObserveWeekStripUseCase)
    factoryOf(::ScaleMealGramsUseCase)
    factory {
        AdjustWaterIntakeUseCase(
            waterRepository = get(),
            healthConnectSyncGateway = get(),
        )
    }
    viewModel {
        DashboardViewModel(
            observeDashboardUseCase = get(),
            observeWeekStripUseCase = get(),
            scaleMealGramsUseCase = get(),
            adjustWaterIntakeUseCase = get(),
            saveMealAsTemplateUseCase = get(),
            resolveDefaultMealSlotUseCase = get(),
            mealRepository = get(),
            profileRepository = get(),
            secureKeyStore = get(),
            drinkContainerRepository = get(),
            appPreferencesRepository = get(),
            wearSyncStatus = get<PhoneWearSyncCoordinator>().status,
            healthConnectSyncGateway = get(),
            observeBackupBannerStateUseCase = get<ObserveBackupBannerStateUseCase>(),
        )
    }
}
