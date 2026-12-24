package com.mgdevlab.opennutrilens.core.di

import com.mgdevlab.opennutrilens.core.data.preferences.LocalAppPreferencesRepository
import com.mgdevlab.opennutrilens.core.database.DatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.features.ailogger.di.aiLoggerModule
import com.mgdevlab.opennutrilens.features.backup.di.backupModule
import com.mgdevlab.opennutrilens.features.barcode.di.barcodeModule
import com.mgdevlab.opennutrilens.features.dashboard.di.dashboardModule
import com.mgdevlab.opennutrilens.features.healthconnect.di.healthConnectModule
import com.mgdevlab.opennutrilens.features.hydration.di.hydrationModule
import com.mgdevlab.opennutrilens.features.meallogger.di.mealLoggerModule
import com.mgdevlab.opennutrilens.features.meals.di.mealsModule
import com.mgdevlab.opennutrilens.features.onboarding.di.onboardingModule
import com.mgdevlab.opennutrilens.features.profile.di.profileModule
import com.mgdevlab.opennutrilens.features.settings.di.settingsModule
import com.mgdevlab.opennutrilens.features.statistics.di.statisticsModule
import com.mgdevlab.opennutrilens.features.wear.di.wearModule
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val coreModule: Module = module {
    single {
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }

    single {
        val json = get<Json>()
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = 90_000L
                connectTimeoutMillis = 20_000L
                socketTimeoutMillis = 90_000L
            }
            install(ContentNegotiation) {
                json(json)
            }
        }
    }

    single {
        OpenNutriLensDatabase(driver = get<DatabaseDriverFactory>().createDriver())
    }

    singleOf(::SnackbarController)
    single<AppPreferencesRepository> { LocalAppPreferencesRepository(get()) }
    viewModel {
        AppViewModel(
            appPreferencesRepository = get(),
            snackbarController = get(),
        )
    }
}

expect fun platformModule(): Module

fun appModules(): List<Module> = listOf(
    coreModule,
    platformModule(),
    profileModule,
    mealsModule,
    barcodeModule,
    hydrationModule,
    onboardingModule,
    mealLoggerModule,
    aiLoggerModule,
    dashboardModule,
    healthConnectModule,
    wearModule,
    backupModule,
    statisticsModule,
    settingsModule,
)
