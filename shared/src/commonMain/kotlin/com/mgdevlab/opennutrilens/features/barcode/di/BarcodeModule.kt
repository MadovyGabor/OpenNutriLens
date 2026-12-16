package com.mgdevlab.opennutrilens.features.barcode.di

import com.mgdevlab.opennutrilens.features.barcode.data.LocalBarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import org.koin.core.module.Module
import org.koin.dsl.module

val barcodeModule: Module = module {
    single<BarcodeCacheRepository> { LocalBarcodeCacheRepository(get()) }
}
