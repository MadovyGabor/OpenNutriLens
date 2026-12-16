package com.mgdevlab.opennutrilens

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.mgdevlab.opennutrilens.core.database.DatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.di.coreModule
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import io.ktor.client.HttpClient
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DatabaseAndDiHostTest {

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun sqlDelightMetadataQueriesCrudWorksInMemory() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OpenNutriLensDatabase.Schema.create(driver)
        val database = OpenNutriLensDatabase(driver)
        val queries = database.appMetadataQueries

        assertNull(queries.selectValueByKey("schema_owner").executeAsOneOrNull())

        queries.upsertValue("schema_owner", "mgdevlab")
        assertEquals("mgdevlab", queries.selectValueByKey("schema_owner").executeAsOneOrNull())

        queries.deleteByKey("schema_owner")
        assertNull(queries.selectValueByKey("schema_owner").executeAsOneOrNull())
        driver.close()
    }

    @Test
    fun koinCoreModuleResolvesDatabaseAndHttpClient() {
        val testDriverModule = module {
            single<DatabaseDriverFactory> {
                object : DatabaseDriverFactory {
                    override fun createDriver(): SqlDriver =
                        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { driver ->
                            OpenNutriLensDatabase.Schema.create(driver)
                        }
                }
            }
        }

        val koinApp = startKoin {
            modules(coreModule, testDriverModule)
        }

        val database = koinApp.koin.get<OpenNutriLensDatabase>()
        val httpClient = koinApp.koin.get<HttpClient>()
        val snackbarController = koinApp.koin.get<SnackbarController>()
        val prefsRepository = koinApp.koin.get<AppPreferencesRepository>()
        val appViewModel = koinApp.koin.get<AppViewModel>()
        assertNotNull(database)
        assertNotNull(httpClient)
        assertNotNull(snackbarController)
        assertNotNull(prefsRepository)
        assertNotNull(appViewModel)
        httpClient.close()
    }
}
