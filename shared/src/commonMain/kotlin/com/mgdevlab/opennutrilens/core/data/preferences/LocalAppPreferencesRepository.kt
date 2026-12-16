package com.mgdevlab.opennutrilens.core.data.preferences

import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

/**
 * SQLDelight-backed [AppPreferencesRepository] storing startup preferences in `app_metadata`.
 */
class LocalAppPreferencesRepository(
    private val database: OpenNutriLensDatabase,
) : AppPreferencesRepository {

    private val preferencesState = MutableStateFlow<AppPreferences?>(null)

    override fun observePreferences(): Flow<AppPreferences> = flow {
        val current = preferencesState.value ?: loadFromDatabase().also {
            preferencesState.value = it
        }
        emit(current)
        preferencesState.asStateFlow().collect { latest ->
            if (latest != null) {
                emit(latest)
            }
        }
    }

    override suspend fun setLanguageTag(
        languageTag: String?,
    ): OperationResult<Unit, AppPreferencesError> = try {
        if (languageTag == null) {
            database.appMetadataQueries.deleteByKey(KEY_LANGUAGE_TAG)
        } else {
            database.appMetadataQueries.upsertValue(KEY_LANGUAGE_TAG, languageTag)
        }
        val updated = (preferencesState.value ?: loadFromDatabase()).copy(languageTag = languageTag)
        preferencesState.value = updated
        OperationResult.Success(Unit)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        OperationResult.Error(AppPreferencesError.WRITE_FAILED)
    }

    private fun loadFromDatabase(): AppPreferences {
        val languageTag = database.appMetadataQueries
            .selectValueByKey(KEY_LANGUAGE_TAG)
            .executeAsOneOrNull()
        val onboardingCompleted = database.appMetadataQueries
            .selectValueByKey(KEY_ONBOARDING_COMPLETED)
            .executeAsOneOrNull()
            ?.toBooleanStrictOrNull()
            ?: false
        return AppPreferences(
            languageTag = languageTag,
            isOnboardingCompleted = onboardingCompleted,
        )
    }

    private companion object {
        const val KEY_LANGUAGE_TAG = "language_tag"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
