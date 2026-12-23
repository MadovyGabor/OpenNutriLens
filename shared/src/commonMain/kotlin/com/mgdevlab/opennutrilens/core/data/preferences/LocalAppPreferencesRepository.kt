package com.mgdevlab.opennutrilens.core.data.preferences

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.mgdevlab.opennutrilens.core.database.App_preferences
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * SQLDelight-backed [AppPreferencesRepository] storing preferences in `app_preferences`.
 */
class LocalAppPreferencesRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AppPreferencesRepository {

    private val queries = database.appPreferencesQueries

    override fun observePreferences(): Flow<AppPreferences> =
        queries.selectPreferences()
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { row -> row?.toDomain() ?: AppPreferences() }
            .distinctUntilChanged()

    override suspend fun setLanguageTag(
        languageTag: String?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateLanguageTag(languageTag)
    }

    override suspend fun setThemeMode(
        themeMode: ThemeMode,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateThemeMode(themeMode.name)
    }

    override suspend fun setAiModelTier(
        aiModelTier: AiModelTier,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateAiModelTier(aiModelTier.name)
    }

    override suspend fun setOnboardingCompleted(
        completed: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateOnboardingCompleted(if (completed) 1L else 0L)
    }

    override suspend fun setHealthConnectSyncEnabled(
        enabled: Boolean,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        queries.updateHealthConnectSyncEnabled(if (enabled) 1L else 0L)
    }

    override suspend fun setModelOverrides(
        fastModelId: String?,
        complexModelId: String?,
        liteModelId: String?,
    ): OperationResult<Unit, AppPreferencesError> = writePreference {
        val normalizedLite = liteModelId?.trim()?.ifEmpty { null }
        val normalizedFast = fastModelId?.trim()?.ifEmpty { null }
        val normalizedComplex = complexModelId?.trim()?.ifEmpty { null }
        queries.updateModelOverrides(normalizedLite, normalizedFast, normalizedComplex)
    }

    private suspend fun writePreference(
        block: () -> Unit,
    ): OperationResult<Unit, AppPreferencesError> = withContext(ioDispatcher) {
        try {
            queries.transaction {
                queries.insertDefaultIfMissing()
                block()
            }
            OperationResult.Success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            OperationResult.Error(AppPreferencesError.WRITE_FAILED)
        }
    }

    private fun App_preferences.toDomain(): AppPreferences = AppPreferences(
        languageTag = language_tag,
        themeMode = enumValueOrDefault(theme_mode, ThemeMode.SYSTEM),
        aiModelTier = enumValueOrDefault(ai_model_tier, AiModelTier.FAST),
        isOnboardingCompleted = onboarding_completed != 0L,
        healthConnectSyncEnabled = health_connect_sync_enabled != 0L,
        liteModelIdOverride = lite_model_id_override,
        fastModelIdOverride = fast_model_id_override,
        complexModelIdOverride = complex_model_id_override,
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
