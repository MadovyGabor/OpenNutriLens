package com.mgdevlab.opennutrilens.features.hydration.di

import com.mgdevlab.opennutrilens.features.hydration.data.LocalWaterRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import org.koin.core.module.Module
import org.koin.dsl.module

val hydrationModule: Module = module {
    single<WaterRepository> { LocalWaterRepository(get()) }
}
