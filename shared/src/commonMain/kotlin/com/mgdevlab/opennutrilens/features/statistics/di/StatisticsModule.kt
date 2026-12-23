package com.mgdevlab.opennutrilens.features.statistics.di

import com.mgdevlab.opennutrilens.features.statistics.data.LocalStatisticsRepository
import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveDayDrillDownUseCase
import com.mgdevlab.opennutrilens.features.statistics.domain.ObserveStatisticsRangeUseCase
import com.mgdevlab.opennutrilens.features.statistics.domain.StatisticsRepository
import com.mgdevlab.opennutrilens.features.statistics.presentation.DayDrillDownViewModel
import com.mgdevlab.opennutrilens.features.statistics.presentation.StatsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val statisticsModule: Module = module {
    single<StatisticsRepository> { LocalStatisticsRepository(database = get()) }
    factoryOf(::ObserveStatisticsRangeUseCase)
    factoryOf(::ObserveDayDrillDownUseCase)
    viewModel {
        StatsViewModel(
            observeStatisticsRangeUseCase = get(),
            profileRepository = get(),
        )
    }
    viewModel { (dateIso: String) ->
        DayDrillDownViewModel(
            dateIso = dateIso,
            observeDayDrillDownUseCase = get(),
        )
    }
}
