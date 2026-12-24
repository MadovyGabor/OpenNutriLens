package com.mgdevlab.opennutrilens.features.wear.di

import com.mgdevlab.opennutrilens.features.wear.data.LocalWearAppliedDeltaRepository
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import com.mgdevlab.opennutrilens.features.wear.domain.ApplyWearWaterDeltaUseCase
import com.mgdevlab.opennutrilens.features.wear.domain.BuildWearSnapshotUseCase
import com.mgdevlab.opennutrilens.features.wear.domain.WearAppliedDeltaRepository
import org.koin.core.module.Module
import org.koin.dsl.module

val wearModule: Module = module {
    single<WearAppliedDeltaRepository> { LocalWearAppliedDeltaRepository(get()) }
    factory { BuildWearSnapshotUseCase() }
    factory {
        ApplyWearWaterDeltaUseCase(
            adjustWaterIntakeUseCase = get(),
            waterRepository = get(),
            drinkContainerRepository = get(),
            appPreferencesRepository = get(),
            wearAppliedDeltaRepository = get(),
        )
    }
    single {
        PhoneWearSyncCoordinator(
            wearSyncBridge = get(),
            observeDashboardUseCase = get(),
            drinkContainerRepository = get(),
            appPreferencesRepository = get(),
            buildWearSnapshotUseCase = get(),
            applyWearWaterDeltaUseCase = get(),
            json = get(),
        )
    }
}
