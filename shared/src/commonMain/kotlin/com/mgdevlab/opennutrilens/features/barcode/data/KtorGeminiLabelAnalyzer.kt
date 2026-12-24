package com.mgdevlab.opennutrilens.features.barcode.data

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.ailogger.data.GeminiContent
import com.mgdevlab.opennutrilens.features.ailogger.data.GeminiGenerateContentRequest
import com.mgdevlab.opennutrilens.features.ailogger.data.GeminiGenerateContentResponse
import com.mgdevlab.opennutrilens.features.ailogger.data.GeminiGenerationConfig
import com.mgdevlab.opennutrilens.features.ailogger.data.GeminiInlineData
import com.mgdevlab.opennutrilens.features.ailogger.data.GeminiPart
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeAiError
import com.mgdevlab.opennutrilens.features.barcode.domain.FrontPhotoExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.GeminiLabelAnalyzer
import com.mgdevlab.opennutrilens.features.barcode.domain.NutritionLabelExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.meallogger.domain.MacroCalculator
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
import kotlinx.serialization.json.JsonObject

/**
 * Ktor implementation of [GeminiLabelAnalyzer] calling Gemini `v1beta` `generateContent` with
 * Structured Output JSON schemas and header-based API key authentication (`x-goog-api-key`).
 */
class KtorGeminiLabelAnalyzer(
    private val httpClient: HttpClient,
    private val json: Json,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
) : GeminiLabelAnalyzer {

    override suspend fun analyzeFrontPhoto(
        apiKey: String,
        photoJpegBase64: String,
        languageTag: String,
        modelId: String,
    ): OperationResult<FrontPhotoExtraction, BarcodeAiError> {
        val rawText = executeGenerateContent(
            apiKey = apiKey,
            modelId = modelId,
            systemInstruction = GeminiLabelPromptBuilder.buildFrontSystemInstruction(languageTag),
            userPrompt = GeminiLabelPromptBuilder.buildFrontUserPrompt(languageTag),
            photoJpegBase64 = photoJpegBase64,
            responseSchema = GeminiLabelSchema.buildFrontSchema(),
        )
        return when (rawText) {
            is OperationResult.Error -> OperationResult.Error(rawText.error)
            is OperationResult.Success -> {
                val payload = try {
                    json.decodeFromString<GeminiFrontPhotoPayload>(stripMarkdownFences(rawText.data))
                } catch (_: SerializationException) {
                    return OperationResult.Error(BarcodeAiError.MalformedResponse)
                }
                OperationResult.Success(
                    FrontPhotoExtraction(
                        productName = payload.productName?.trim()?.ifEmpty { null },
                        brand = payload.brand?.trim()?.ifEmpty { null },
                        packageWeightG = sanitizePositive(payload.packageWeightG),
                        unit = parseUnit(payload.unit),
                    ),
                )
            }
        }
    }

    override suspend fun analyzeNutritionLabel(
        apiKey: String,
        photoJpegBase64: String,
        languageTag: String,
        modelId: String,
    ): OperationResult<NutritionLabelExtraction, BarcodeAiError> {
        val rawText = executeGenerateContent(
            apiKey = apiKey,
            modelId = modelId,
            systemInstruction = GeminiLabelPromptBuilder.buildNutritionSystemInstruction(languageTag),
            userPrompt = GeminiLabelPromptBuilder.buildNutritionUserPrompt(),
            photoJpegBase64 = photoJpegBase64,
            responseSchema = GeminiLabelSchema.buildNutritionSchema(),
        )
        return when (rawText) {
            is OperationResult.Error -> OperationResult.Error(rawText.error)
            is OperationResult.Success -> {
                val payload = try {
                    json.decodeFromString<GeminiNutritionLabelPayload>(stripMarkdownFences(rawText.data))
                } catch (_: SerializationException) {
                    return OperationResult.Error(BarcodeAiError.MalformedResponse)
                }
                OperationResult.Success(
                    NutritionLabelExtraction(
                        caloriesPer100g = sanitizeNonNegative(payload.caloriesPer100g),
                        proteinPer100g = sanitizeNonNegative(payload.proteinPer100g),
                        carbsPer100g = sanitizeNonNegative(payload.carbsPer100g),
                        fatPer100g = sanitizeNonNegative(payload.fatPer100g),
                        servingWeightG = sanitizePositive(payload.servingWeightG),
                        packageWeightG = sanitizePositive(payload.packageWeightG),
                        unit = parseUnit(payload.unit),
                    ),
                )
            }
        }
    }

    private suspend fun executeGenerateContent(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        userPrompt: String,
        photoJpegBase64: String,
        responseSchema: JsonObject,
    ): OperationResult<String, BarcodeAiError> {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            return OperationResult.Error(BarcodeAiError.MissingApiKey)
        }
        val payload = GeminiGenerateContentRequest(
            systemInstruction = GeminiContent(
                parts = listOf(GeminiPart(text = systemInstruction)),
            ),
            contents = listOf(
                GeminiContent(
                    role = "user",
                    parts = listOf(
                        GeminiPart(
                            inlineData = GeminiInlineData(
                                mimeType = MIME_TYPE_JPEG,
                                data = photoJpegBase64,
                            ),
                        ),
                        GeminiPart(text = userPrompt),
                    ),
                ),
            ),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.1,
                responseMimeType = "application/json",
                responseSchema = responseSchema,
            ),
        )

        val url = "$GEMINI_MODELS_BASE_URL/$modelId:generateContent"
        val hasHttpTimeoutPlugin = httpClient.pluginOrNull(HttpTimeout) != null

        return try {
            val response = withContext(Dispatchers.Default) {
                withTimeout(timeoutMillis) {
                    httpClient.post(url) {
                        header(API_KEY_HEADER, cleanedKey)
                        contentType(ContentType.Application.Json)
                        if (hasHttpTimeoutPlugin) {
                            timeout {
                                requestTimeoutMillis = timeoutMillis
                                socketTimeoutMillis = timeoutMillis
                            }
                        }
                        setBody(payload)
                    }
                }
            }

            val rawBody = response.bodyAsText()
            when (val status = response.status.value) {
                in 200..299 -> {
                    val envelope = try {
                        json.decodeFromString<GeminiGenerateContentResponse>(rawBody)
                    } catch (_: SerializationException) {
                        return OperationResult.Error(BarcodeAiError.MalformedResponse)
                    }
                    val text = envelope.candidates
                        .firstOrNull()
                        ?.content
                        ?.parts
                        ?.firstOrNull { !it.text.isNullOrBlank() }
                        ?.text
                        ?: return OperationResult.Error(BarcodeAiError.MalformedResponse)
                    OperationResult.Success(text)
                }
                401, 403 -> OperationResult.Error(BarcodeAiError.InvalidApiKey)
                429 -> OperationResult.Error(BarcodeAiError.RateLimited)
                400 -> if (isInvalidApiKeyBody(rawBody)) {
                    OperationResult.Error(BarcodeAiError.InvalidApiKey)
                } else {
                    OperationResult.Error(BarcodeAiError.ServerError(400))
                }
                else -> OperationResult.Error(BarcodeAiError.ServerError(status))
            }
        } catch (_: TimeoutCancellationException) {
            OperationResult.Error(BarcodeAiError.Timeout)
        } catch (_: HttpRequestTimeoutException) {
            OperationResult.Error(BarcodeAiError.Timeout)
        } catch (_: SerializationException) {
            OperationResult.Error(BarcodeAiError.MalformedResponse)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            if (throwable.isTimeoutError()) {
                OperationResult.Error(BarcodeAiError.Timeout)
            } else {
                OperationResult.Error(BarcodeAiError.OfflineOrNetwork)
            }
        }
    }

    private fun parseUnit(raw: String?): ProductUnit? = when (raw?.trim()?.uppercase()) {
        "ML" -> ProductUnit.ML
        "G" -> ProductUnit.G
        else -> null
    }

    private fun sanitizeNonNegative(value: Double?): Double? =
        value?.takeIf { it.isFinite() && it >= 0.0 }?.let(MacroCalculator::roundOneDecimal)

    private fun sanitizePositive(value: Double?): Double? =
        value?.takeIf { it.isFinite() && it > 0.0 }?.let(MacroCalculator::roundOneDecimal)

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

    private companion object {
        const val GEMINI_MODELS_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        const val API_KEY_HEADER = "x-goog-api-key"
        const val MIME_TYPE_JPEG = "image/jpeg"
        const val DEFAULT_TIMEOUT_MILLIS = 30_000L
    }
}
