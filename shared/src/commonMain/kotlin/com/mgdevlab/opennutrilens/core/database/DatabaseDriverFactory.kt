package com.mgdevlab.opennutrilens.core.database

import app.cash.sqldelight.db.SqlDriver

/** Creates a platform-specific SQLDelight driver for [OpenNutriLensDatabase]. */
interface DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}
