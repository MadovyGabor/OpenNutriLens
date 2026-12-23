package com.mgdevlab.opennutrilens.features.settings.data

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyTestResult
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyValidator
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Lightweight zero-token Ktor validator calling `GET /v1beta/models/{modelId}` with the API key
 * passed strictly inside the `x-goog-api-key` header (never in URL query parameters).
 */
class KtorGeminiKeyValidator(
    private val httpClient: HttpClient,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
) : GeminiKeyValidator {

    override suspend fun testApiKey(
        apiKey: String,
        modelTier: AiModelTier,
        modelIdOverride: String?,
    ): GeminiKeyTestResult {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return GeminiKeyTestResult.BlankKey
        }

        val modelId = modelIdOverride?.trim()?.ifEmpty { null } ?: AiModelConfig.modelIdFor(modelTier)
        val url = "$GEMINI_MODELS_BASE_URL/$modelId"

        return try {
            val response = withContext(Dispatchers.Default) {
                withTimeout(timeoutMillis) {
                    httpClient.get(url) {
                        header(API_KEY_HEADER, cleanedKey)
                    }
                }
            }
            when (val status = response.status.value) {
                in 200..299 -> GeminiKeyTestResult.Valid
                400, 401, 403 -> GeminiKeyTestResult.InvalidKey
                429 -> GeminiKeyTestResult.RateLimited
                else -> GeminiKeyTestResult.ServerError(status)
            }
        } catch (_: TimeoutCancellationException) {
            GeminiKeyTestResult.NetworkError
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            GeminiKeyTestResult.NetworkError
        }
    }

    private companion object {
        const val GEMINI_MODELS_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        const val API_KEY_HEADER = "x-goog-api-key"
        const val DEFAULT_TIMEOUT_MILLIS = 10_000L
    }
}
