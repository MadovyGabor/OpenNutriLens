package com.mgdevlab.opennutrilens.features.ailogger.di

import com.mgdevlab.opennutrilens.features.ailogger.data.KtorGeminiMealAnalyzer
import com.mgdevlab.opennutrilens.features.ailogger.domain.AnalyzeMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.domain.GeminiMealAnalyzer
import com.mgdevlab.opennutrilens.features.ailogger.domain.RefineMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.domain.SaveAiMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val aiLoggerModule: Module = module {
    single<GeminiMealAnalyzer> {
        KtorGeminiMealAnalyzer(
            httpClient = get(),
            json = get(),
        )
    }
    factory {
        AnalyzeMealUseCase(
            geminiKeyRepository = get(),
            appPreferencesRepository = get(),
            mealPhotoStorage = get(),
            geminiMealAnalyzer = get(),
        )
    }
    factory {
        RefineMealUseCase(
            geminiKeyRepository = get(),
            appPreferencesRepository = get(),
            mealPhotoStorage = get(),
            geminiMealAnalyzer = get(),
        )
    }
    factory {
        SaveAiMealUseCase(
            mealRepository = get(),
            saveMealAsTemplateUseCase = get(),
            healthConnectSyncGateway = get(),
        )
    }
    viewModel {
        AiLoggerViewModel(
            geminiKeyRepository = get(),
            mealPhotoStorage = get(),
            analyzeMealUseCase = get(),
            refineMealUseCase = get(),
            saveAiMealUseCase = get(),
            searchLocalFoodsUseCase = get(),
        )
    }
}
