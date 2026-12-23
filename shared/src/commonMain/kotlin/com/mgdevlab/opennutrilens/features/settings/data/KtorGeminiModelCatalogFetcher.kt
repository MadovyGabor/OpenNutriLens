package com.mgdevlab.opennutrilens.features.settings.data

import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelCatalogFetcher
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelInfo
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelsFetchResult
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Ktor implementation fetching `GET /v1beta/models` with `x-goog-api-key` header and filtering
 * to `generateContent`-capable Gemini models.
 */
class KtorGeminiModelCatalogFetcher(
    private val httpClient: HttpClient,
    private val json: Json,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
) : GeminiModelCatalogFetcher {

    override suspend fun fetchAvailableModels(apiKey: String): GeminiModelsFetchResult {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return GeminiModelsFetchResult.BlankKey
        }

        return try {
            val response = withContext(Dispatchers.Default) {
                withTimeout(timeoutMillis) {
                    httpClient.get(GEMINI_MODELS_LIST_URL) {
                        header(API_KEY_HEADER, cleanedKey)
                    }
                }
            }
            when (val status = response.status.value) {
                in 200..299 -> {
                    val body = response.bodyAsText()
                    val parsed = json.decodeFromString<GeminiModelsListResponseDto>(body)
                    val models = parsed.models
                        .asSequence()
                        .filter { dto ->
                            dto.supportedGenerationMethods.any {
                                it.equals(GENERATE_CONTENT_METHOD, ignoreCase = true)
                            }
                        }
                        .map { dto ->
                            val id = dto.name.removePrefix("models/").trim()
                            GeminiModelInfo(
                                id = id,
                                displayName = dto.displayName?.trim()?.ifEmpty { null } ?: id,
                                description = dto.description?.trim()?.ifEmpty { null },
                            )
                        }
                        .filter { isGeneralNutritionModel(it.id) }
                        .distinctBy { it.id }
                        .sortedWith(modelComparator)
                        .toList()
                    GeminiModelsFetchResult.Success(models)
                }
                400, 401, 403 -> GeminiModelsFetchResult.InvalidKey
                429 -> GeminiModelsFetchResult.RateLimited
                else -> GeminiModelsFetchResult.ServerError(status)
            }
        } catch (_: TimeoutCancellationException) {
            GeminiModelsFetchResult.NetworkError
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            GeminiModelsFetchResult.NetworkError
        }
    }

    @Serializable
    private data class GeminiModelsListResponseDto(
        val models: List<GeminiModelItemDto> = emptyList(),
    )

    @Serializable
    private data class GeminiModelItemDto(
        val name: String = "",
        val displayName: String? = null,
        val description: String? = null,
        val supportedGenerationMethods: List<String> = emptyList(),
    )

    private companion object {
        const val GEMINI_MODELS_LIST_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        const val API_KEY_HEADER = "x-goog-api-key"
        const val GENERATE_CONTENT_METHOD = "generateContent"
        const val DEFAULT_TIMEOUT_MILLIS = 10_000L

        val EXCLUDED_SUBSTRINGS = listOf(
            "transcribe",
            "robotics",
            "tts",
            "audio",
            "image",
            "embedding",
            "live",
            "computer-use",
            "deep-research",
            "nano-banana",
            "customtools",
            "thinking",
        )

        val VERSION_REGEX = Regex("""(\d+)(?:\.(\d+))?""")

        fun isGeneralNutritionModel(id: String): Boolean {
            val lower = id.lowercase()
            if (!lower.startsWith("gemini")) return false
            return EXCLUDED_SUBSTRINGS.none { it in lower }
        }

        val modelComparator = compareByDescending<GeminiModelInfo> { info ->
            val lower = info.id.lowercase()
            lower.endsWith("-latest")
        }.thenByDescending { info ->
            val match = VERSION_REGEX.find(info.id)
            val major = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val minor = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            major * 100 + minor
        }.thenByDescending { info ->
            val lower = info.id.lowercase()
            "preview" !in lower && "exp" !in lower
        }.thenBy { it.id.lowercase() }
    }
}
