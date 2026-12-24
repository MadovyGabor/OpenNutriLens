package com.mgdevlab.opennutrilens.features.meallogger.di

import com.mgdevlab.opennutrilens.features.meallogger.data.StaticBaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogManualMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogSearchResultUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.LogTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.ResolveDefaultMealSlotUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val mealLoggerModule: Module = module {
    single<BaseFoodCatalog> { StaticBaseFoodCatalog() }
    factoryOf(::ResolveDefaultMealSlotUseCase)
    factoryOf(::SearchLocalFoodsUseCase)
    factory { SaveMealAsTemplateUseCase(templateRepository = get()) }
    factory {
        LogManualMealUseCase(
            mealRepository = get(),
            saveMealAsTemplateUseCase = get(),
            healthConnectSyncGateway = get(),
        )
    }
    factory {
        LogSearchResultUseCase(
            mealRepository = get(),
            templateRepository = get(),
            healthConnectSyncGateway = get(),
        )
    }
    factory {
        LogTemplateUseCase(
            mealRepository = get(),
            templateRepository = get(),
            healthConnectSyncGateway = get(),
        )
    }
    factory {
        CreateTemplateUseCase(templateRepository = get())
    }
    viewModel {
        MealLoggerViewModel(
            searchLocalFoodsUseCase = get(),
            searchOpenFoodFactsUseCase = get(),
            barcodeCacheRepository = get(),
            logManualMealUseCase = get(),
            logSearchResultUseCase = get(),
            logTemplateUseCase = get(),
            createTemplateUseCase = get(),
            mealRepository = get(),
            templateRepository = get(),
            profileRepository = get(),
        )
    }
}
