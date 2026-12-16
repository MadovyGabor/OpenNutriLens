package com.mgdevlab.opennutrilens.core.di

import com.mgdevlab.opennutrilens.core.database.DatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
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
            install(ContentNegotiation) {
                json(json)
            }
        }
    }

    single {
        OpenNutriLensDatabase(driver = get<DatabaseDriverFactory>().createDriver())
    }
}

expect fun platformModule(): Module

fun appModules(): List<Module> = listOf(
    coreModule,
    platformModule(),
)
