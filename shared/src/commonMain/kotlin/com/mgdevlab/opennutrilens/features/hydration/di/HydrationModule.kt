package com.mgdevlab.opennutrilens.features.hydration.di

import com.mgdevlab.opennutrilens.features.hydration.data.LocalDrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.data.LocalWaterRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.SaveDrinkContainerUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import org.koin.core.module.Module
import org.koin.dsl.module

val hydrationModule: Module = module {
    single<WaterRepository> { LocalWaterRepository(get()) }
    single<DrinkContainerRepository> { LocalDrinkContainerRepository(get()) }
    factory {
        SaveDrinkContainerUseCase(
            containerRepository = get(),
            appPreferencesRepository = get(),
        )
    }
}
