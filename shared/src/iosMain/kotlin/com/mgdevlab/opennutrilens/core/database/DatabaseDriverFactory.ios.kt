package com.mgdevlab.opennutrilens.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import co.touchlab.sqliter.JournalMode

class IosDatabaseDriverFactory : DatabaseDriverFactory {
    override fun createDriver(): SqlDriver =
        NativeSqliteDriver(
            schema = OpenNutriLensDatabase.Schema,
            name = DATABASE_NAME,
            onConfiguration = { config ->
                config.copy(
                    journalMode = JournalMode.WAL,
                    extendedConfig = DatabaseConfiguration.Extended(
                        foreignKeyConstraints = true,
                    ),
                )
            },
        )

    private companion object {
        const val DATABASE_NAME = "opennutrilens.db"
    }
}
