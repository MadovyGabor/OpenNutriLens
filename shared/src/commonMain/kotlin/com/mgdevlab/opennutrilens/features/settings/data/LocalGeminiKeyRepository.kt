package com.mgdevlab.opennutrilens.features.settings.data

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.SettingsError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [GeminiKeyRepository] backed by platform hardware-encrypted [SecureKeyStore].
 */
class LocalGeminiKeyRepository(
    private val secureKeyStore: SecureKeyStore,
) : GeminiKeyRepository {

    private val hasApiKeyFlow = MutableStateFlow(readHasKey())

    override fun observeHasApiKey(): Flow<Boolean> = hasApiKeyFlow.asStateFlow()

    override fun getApiKey(): String? = runCatching {
        secureKeyStore.getString(SecureKeyStore.GEMINI_API_KEY)?.takeIf { it.isNotBlank() }
    }.getOrNull()

    override fun saveApiKey(apiKey: String): OperationResult<Unit, SettingsError> {
        val cleaned = apiKey.trim().replace("\n", "").replace("\r", "")
        if (cleaned.isEmpty()) {
            return OperationResult.Error(SettingsError.INVALID_INPUT)
        }
        return runCatching {
            secureKeyStore.putString(SecureKeyStore.GEMINI_API_KEY, cleaned)
            hasApiKeyFlow.value = true
        }.fold(
            onSuccess = { OperationResult.Success(Unit) },
            onFailure = { OperationResult.Error(SettingsError.KEY_STORE_FAILED) },
        )
    }

    override fun clearApiKey(): OperationResult<Unit, SettingsError> = runCatching {
        secureKeyStore.remove(SecureKeyStore.GEMINI_API_KEY)
        hasApiKeyFlow.value = false
    }.fold(
        onSuccess = { OperationResult.Success(Unit) },
        onFailure = { OperationResult.Error(SettingsError.KEY_STORE_FAILED) },
    )

    override fun refreshKeyStatus() {
        hasApiKeyFlow.value = readHasKey()
    }

    private fun readHasKey(): Boolean = !getApiKey().isNullOrBlank()
}
