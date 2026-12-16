package com.mgdevlab.opennutrilens.core.domain.preferences

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for observing and updating application-level preferences.
 */
interface AppPreferencesRepository {
    /** Emits the latest [AppPreferences] whenever they change. */
    fun observePreferences(): Flow<AppPreferences>

    /** Persists [languageTag] (`null` resets to system default). */
    suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError>
}
