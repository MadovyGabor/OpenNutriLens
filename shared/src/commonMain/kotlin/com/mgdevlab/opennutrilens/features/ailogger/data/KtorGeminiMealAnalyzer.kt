package com.mgdevlab.opennutrilens.features.ailogger.data

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisRequest
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisResult
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealRefinementRequest
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiParsedItem
import com.mgdevlab.opennutrilens.features.ailogger.domain.GeminiMealAnalyzer
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Ktor implementation of [GeminiMealAnalyzer] calling Gemini `v1beta` `generateContent` with
 * Structured Output JSON schema and header-based API key authentication (`x-goog-api-key`).
 */
class KtorGeminiMealAnalyzer(
    private val httpClient: HttpClient,
    private val json: Json,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
    private val complexTimeoutMillis: Long = COMPLEX_TIMEOUT_MILLIS,
) : GeminiMealAnalyzer {

    override suspend fun analyzeMeal(
        apiKey: String,
        request: AiMealAnalysisRequest,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError> {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return OperationResult.Error(AiLoggerError.MissingApiKey)
        }
        val userPrompt = GeminiPromptBuilder.buildInitialUserPrompt(
            promptText = request.promptText,
            hasPhoto = !request.photoJpegBase64.isNullOrBlank(),
            languageTag = request.languageTag,
        )
        return executeGenerateContent(
            apiKey = cleanedKey,
            modelTier = request.modelTier,
            modelId = request.modelId,
            languageTag = request.languageTag,
            userPrompt = userPrompt,
            photoJpegBase64 = request.photoJpegBase64,
        )
    }

    override suspend fun refineMeal(
        apiKey: String,
        request: AiMealRefinementRequest,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError> {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return OperationResult.Error(AiLoggerError.MissingApiKey)
        }
        val userPrompt = GeminiPromptBuilder.buildRefinementUserPrompt(
            currentDraft = request.currentDraft,
            refinementInstruction = request.refinementInstruction,
            hasPhoto = !request.photoJpegBase64.isNullOrBlank(),
            languageTag = request.languageTag,
        )
        return executeGenerateContent(
            apiKey = cleanedKey,
            modelTier = request.modelTier,
            modelId = request.modelId,
            languageTag = request.languageTag,
            userPrompt = userPrompt,
            photoJpegBase64 = request.photoJpegBase64,
        )
    }

    private suspend fun executeGenerateContent(
        apiKey: String,
        modelTier: AiModelTier,
        modelId: String,
        languageTag: String,
        userPrompt: String,
        photoJpegBase64: String?,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError> {
        val userParts = buildList {
            if (!photoJpegBase64.isNullOrBlank()) {
                add(
                    GeminiPart(
                        inlineData = GeminiInlineData(
                            mimeType = MIME_TYPE_JPEG,
                            data = photoJpegBase64,
                        ),
                    ),
                )
            }
            add(GeminiPart(text = userPrompt))
        }

        val payload = GeminiGenerateContentRequest(
            systemInstruction = GeminiContent(
                parts = listOf(GeminiPart(text = GeminiPromptBuilder.buildSystemInstruction(languageTag))),
            ),
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = userParts,
                ),
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.2,
                responseMimeType = "application/json",
                responseSchema = GeminiMealSchema.buildResponseSchema(),
            ),
        )

        val url = "$GEMINI_MODELS_BASE_URL/$modelId:generateContent"
        val effectiveTimeout = if (modelTier == AiModelTier.COMPLEX) {
            complexTimeoutMillis
        } else {
            timeoutMillis
        }
        val hasHttpTimeoutPlugin = httpClient.pluginOrNull(HttpTimeout) != null

        return try {
            val response = withContext(Dispatchers.Default) {
                withTimeout(effectiveTimeout) {
                    httpClient.post(url) {
                        header(API_KEY_HEADER, apiKey)
                        contentType(ContentType.Application.Json)
                        if (hasHttpTimeoutPlugin) {
                            timeout {
                                requestTimeoutMillis = effectiveTimeout
                                socketTimeoutMillis = effectiveTimeout
                            }
                        }
                        setBody(payload)
                    }
                }
            }

            val rawBody = response.bodyAsText()
            when (val status = response.status.value) {
                in 200..299 -> parseSuccessBody(rawBody, modelTier, modelId)
                401, 403 -> OperationResult.Error(AiLoggerError.InvalidApiKey)
                429 -> OperationResult.Error(AiLoggerError.RateLimited)
                400 -> if (isInvalidApiKeyBody(rawBody)) {
                    OperationResult.Error(AiLoggerError.InvalidApiKey)
                } else {
                    OperationResult.Error(AiLoggerError.ServerError(400))
                }
                else -> OperationResult.Error(AiLoggerError.ServerError(status))
            }
        } catch (_: TimeoutCancellationException) {
            OperationResult.Error(AiLoggerError.Timeout)
        } catch (_: HttpRequestTimeoutException) {
            OperationResult.Error(AiLoggerError.Timeout)
        } catch (_: SerializationException) {
            OperationResult.Error(AiLoggerError.MalformedResponse)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            if (throwable.isTimeoutError()) {
                OperationResult.Error(AiLoggerError.Timeout)
            } else {
                runCatching {
                    val safeMsg = throwable.message?.take(200).orEmpty()
                    println("OpenNutriLens Gemini request error: ${throwable::class.simpleName}: $safeMsg")
                }
                OperationResult.Error(AiLoggerError.OfflineOrNetwork)
            }
        }
    }

    private fun Throwable.isTimeoutError(): Boolean {
        var current: Throwable? = this
        var depth = 0
        while (current != null && depth < 6) {
            if (current is TimeoutCancellationException || current is HttpRequestTimeoutException) {
                return true
            }
            val className = current::class.simpleName.orEmpty()
            if (className.contains("Timeout", ignoreCase = true) ||
                className.contains("SocketTimeout", ignoreCase = true)
            ) {
                return true
            }
            current = current.cause
            depth++
        }
        return false
    }

    private fun parseSuccessBody(
        rawBody: String,
        modelTier: AiModelTier,
        modelId: String,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError> {
        val envelope = try {
            json.decodeFromString<GeminiGenerateContentResponse>(rawBody)
        } catch (_: SerializationException) {
            return OperationResult.Error(AiLoggerError.MalformedResponse)
        }

        val partText = envelope.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull { !it.text.isNullOrBlank() }
            ?.text
            ?: return OperationResult.Error(AiLoggerError.MalformedResponse)

        val cleanedJson = stripMarkdownFences(partText)
        val mealPayload = try {
            json.decodeFromString<GeminiMealJsonPayload>(cleanedJson)
        } catch (_: SerializationException) {
            return OperationResult.Error(AiLoggerError.MalformedResponse)
        }

        val mealName = mealPayload.mealName.trim()
        val parsedItems = mealPayload.items
            .filter { it.name.isNotBlank() }
            .map { it.toDomainItem(isHiddenFat = false) }
        val parsedHiddenFats = mealPayload.hiddenFats
            .filter { it.name.isNotBlank() }
            .map { it.toDomainItem(isHiddenFat = true) }

        if (mealName.isEmpty() || (parsedItems.isEmpty() && parsedHiddenFats.isEmpty())) {
            return OperationResult.Error(AiLoggerError.MalformedResponse)
        }

        val confidence = when (mealPayload.confidence.trim().lowercase()) {
            "high" -> AiConfidence.HIGH
            "low" -> AiConfidence.LOW
            else -> AiConfidence.MEDIUM
        }

        return OperationResult.Success(
            AiMealAnalysisResult(
                mealName = mealName,
                confidence = confidence,
                items = parsedItems,
                hiddenFats = parsedHiddenFats,
                assumptions = mealPayload.assumptions?.trim()?.ifEmpty { null },
                usedModelTier = modelTier,
                usedModelId = modelId,
            ),
        )
    }

    private fun GeminiMealItemPayload.toDomainItem(isHiddenFat: Boolean): AiParsedItem = AiParsedItem(
        name = name.trim(),
        grams = sanitizeNumber(grams),
        caloriesKcal = sanitizeNumber(caloriesKcal),
        proteinG = sanitizeNumber(proteinG),
        carbsG = sanitizeNumber(carbsG),
        fatG = sanitizeNumber(fatG),
        isHiddenFat = isHiddenFat,
    )

    private fun sanitizeNumber(value: Double): Double {
        if (!value.isFinite() || value < 0.0) return 0.0
        return MacroCalculator.roundOneDecimal(value)
    }

    private fun stripMarkdownFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val afterOpening = trimmed
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
        return afterOpening.removeSuffix("```").trim()
    }

    private fun isInvalidApiKeyBody(body: String): Boolean =
        body.contains("API_KEY_INVALID", ignoreCase = true) ||
            body.contains("API key not valid", ignoreCase = true)

    private companion object {
        const val GEMINI_MODELS_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        const val API_KEY_HEADER = "x-goog-api-key"
        const val MIME_TYPE_JPEG = "image/jpeg"
        const val DEFAULT_TIMEOUT_MILLIS = 60_000L
        const val COMPLEX_TIMEOUT_MILLIS = 90_000L
    }
}
