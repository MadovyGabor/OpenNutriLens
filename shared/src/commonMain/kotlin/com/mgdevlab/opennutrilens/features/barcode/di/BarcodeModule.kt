package com.mgdevlab.opennutrilens.features.barcode.di

import com.mgdevlab.opennutrilens.features.barcode.data.KtorGeminiLabelAnalyzer
import com.mgdevlab.opennutrilens.features.barcode.data.KtorOpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.data.LocalBarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.AnalyzeBarcodeLabelUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.GeminiLabelAnalyzer
import com.mgdevlab.opennutrilens.features.barcode.domain.LookupBarcodeUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.MergeLabelExtractionsUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.domain.SaveBarcodeProductUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.SearchOpenFoodFactsUseCase
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val barcodeModule: Module = module {
    single<BarcodeCacheRepository> {
        LocalBarcodeCacheRepository(
            database = get(),
            mealPhotoStorage = get(),
        )
    }
    single<OpenFoodFactsClient> {
        KtorOpenFoodFactsClient(
            httpClient = get(),
            json = get(),
        )
    }
    single<GeminiLabelAnalyzer> {
        KtorGeminiLabelAnalyzer(
            httpClient = get(),
            json = get(),
        )
    }
    factory {
        LookupBarcodeUseCase(
            barcodeCacheRepository = get(),
            openFoodFactsClient = get(),
        )
    }
    factory {
        SearchOpenFoodFactsUseCase(
            openFoodFactsClient = get(),
        )
    }
    factory {
        AnalyzeBarcodeLabelUseCase(
            geminiKeyRepository = get(),
            appPreferencesRepository = get(),
            mealPhotoStorage = get(),
            geminiLabelAnalyzer = get(),
        )
    }
    factoryOf(::MergeLabelExtractionsUseCase)
    factory {
        SaveBarcodeProductUseCase(
            barcodeCacheRepository = get(),
            mealPhotoStorage = get(),
        )
    }
    viewModel {
        BarcodeViewModel(
            barcodeScannerBridge = get(),
            lookupBarcodeUseCase = get(),
            analyzeBarcodeLabelUseCase = get(),
            mergeLabelExtractionsUseCase = get(),
            saveBarcodeProductUseCase = get(),
            geminiKeyRepository = get(),
            mealPhotoStorage = get(),
            barcodeCacheRepository = get(),
        )
    }
}
