package com.mgdevlab.opennutrilens.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

class IosDatabaseDriverFactory : DatabaseDriverFactory {
    override fun createDriver(): SqlDriver =
        NativeSqliteDriver(
            schema = OpenNutriLensDatabase.Schema,
            name = DATABASE_NAME,
        )

    private companion object {
        const val DATABASE_NAME = "opennutrilens.db"
    }
}
