package com.mgdevlab.opennutrilens.features.settings.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow

/**
 * Domain repository abstracting encrypted BYOK Gemini API key storage and reactive presence state.
 */
interface GeminiKeyRepository {
    /** Emits `true` whenever a non-blank Gemini API key is saved locally. */
    fun observeHasApiKey(): Flow<Boolean>

    /** Returns the currently stored Gemini API key, or `null` if not configured. */
    fun getApiKey(): String?

    /** Persists a trimmed non-blank Gemini API key. */
    fun saveApiKey(apiKey: String): OperationResult<Unit, SettingsError>

    /** Removes the saved Gemini API key from secure storage. */
    fun clearApiKey(): OperationResult<Unit, SettingsError>

    /** Re-reads the secure store and updates [observeHasApiKey] subscribers. */
    fun refreshKeyStatus()
}
