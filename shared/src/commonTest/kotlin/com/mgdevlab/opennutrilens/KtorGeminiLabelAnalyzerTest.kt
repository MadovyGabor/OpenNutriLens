package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.features.barcode.data.GeminiLabelSchema
import com.mgdevlab.opennutrilens.features.barcode.data.KtorGeminiLabelAnalyzer
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeAiError
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class KtorGeminiLabelAnalyzerTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun testClient(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(json)
        }
    }

    @Test
    fun analyzeFrontPhotoSendsApiKeyHeaderAndParsesExtraction() = runTest {
        var capturedKey: String? = null
        var capturedUrl: String? = null
        val engine = MockEngine { request ->
            capturedKey = request.headers["x-goog-api-key"]
            capturedUrl = request.url.toString()
            respond(
                content = """
                    {
                      "candidates": [
                        {
                          "content": {
                            "parts": [
                              {
                                "text": "{\"productName\":\"Mizo Kakaó\",\"brand\":\"Mizo\",\"packageWeightG\":450,\"unit\":\"ML\"}"
                              }
                            ]
                          }
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val analyzer = KtorGeminiLabelAnalyzer(testClient(engine), json)
        val result = analyzer.analyzeFrontPhoto(
            apiKey = "test-secret-key",
            photoJpegBase64 = "abc123",
            languageTag = "hu",
            modelId = AiModelConfig.LITE_MODEL_ID,
        )

        assertEquals("test-secret-key", capturedKey)
        assertEquals(false, capturedUrl?.contains("test-secret-key") == true)
        assertEquals(true, capturedUrl?.contains(AiModelConfig.LITE_MODEL_ID) == true)
        val extraction = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.barcode.domain.FrontPhotoExtraction, BarcodeAiError>>(result).data
        assertEquals("Mizo Kakaó", extraction.productName)
        assertEquals("Mizo", extraction.brand)
        assertEquals(450.0, extraction.packageWeightG)
        assertEquals(ProductUnit.ML, extraction.unit)
    }

    @Test
    fun analyzeNutritionLabelStripsMarkdownFencesAndSanitizesNegativeNumbers() = runTest {
        val engine = MockEngine {
            respond(
                content = """
                    {
                      "candidates": [
                        {
                          "content": {
                            "parts": [
                              {
                                "text": "```json\n{\"caloriesPer100g\":240.44,\"proteinPer100g\":12.3,\"carbsPer100g\":-5.0,\"fatPer100g\":8.1,\"servingWeightG\":30,\"unit\":\"G\"}\n```"
                              }
                            ]
                          }
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val analyzer = KtorGeminiLabelAnalyzer(testClient(engine), json)
        val result = analyzer.analyzeNutritionLabel("key", "abc", "en", AiModelConfig.LITE_MODEL_ID)
        val extraction = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.barcode.domain.NutritionLabelExtraction, BarcodeAiError>>(result).data
        assertEquals(240.4, extraction.caloriesPer100g)
        assertEquals(12.3, extraction.proteinPer100g)
        assertNull(extraction.carbsPer100g)
        assertEquals(8.1, extraction.fatPer100g)
        assertEquals(30.0, extraction.servingWeightG)
        assertEquals(ProductUnit.G, extraction.unit)
    }

    @Test
    fun errorMappingHandlesInvalidKeyRateLimitAndMalformedJson() = runTest {
        val engine401 = MockEngine { respond("", HttpStatusCode.Unauthorized) }
        assertEquals(
            BarcodeAiError.InvalidApiKey,
            assertIs<OperationResult.Error<*, *>>(
                KtorGeminiLabelAnalyzer(testClient(engine401), json)
                    .analyzeFrontPhoto("bad", "abc", "en", AiModelConfig.LITE_MODEL_ID),
            ).error,
        )

        val engine429 = MockEngine { respond("", HttpStatusCode.TooManyRequests) }
        assertEquals(
            BarcodeAiError.RateLimited,
            assertIs<OperationResult.Error<*, *>>(
                KtorGeminiLabelAnalyzer(testClient(engine429), json)
                    .analyzeFrontPhoto("key", "abc", "en", AiModelConfig.LITE_MODEL_ID),
            ).error,
        )

        val malformedEngine = MockEngine {
            respond(
                content = """{ "candidates": [{ "content": { "parts": [{ "text": "not-json" }] } }] }""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        assertEquals(
            BarcodeAiError.MalformedResponse,
            assertIs<OperationResult.Error<*, *>>(
                KtorGeminiLabelAnalyzer(testClient(malformedEngine), json)
                    .analyzeNutritionLabel("key", "abc", "en", AiModelConfig.LITE_MODEL_ID),
            ).error,
        )
    }

    @Test
    fun strictFlatOcrSchemaOmitsSuggestedPortionsAndHandlesNullOptionalFields() = runTest {
        val frontSchema = GeminiLabelSchema.buildFrontSchema().toString()
        val nutritionSchema = GeminiLabelSchema.buildNutritionSchema().toString()
        assertEquals(false, frontSchema.contains("suggestedPortions"))
        assertEquals(false, nutritionSchema.contains("suggestedPortions"))

        val engine = MockEngine {
            respond(
                content = """
                    {
                      "candidates": [
                        {
                          "content": {
                            "parts": [
                              {
                                "text": "{\"productName\":\"Kefir\",\"brand\":null,\"packageWeightG\":null,\"unit\":\"G\",\"suggestedPortions\":null}"
                              }
                            ]
                          }
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val analyzer = KtorGeminiLabelAnalyzer(testClient(engine), json)
        val result = analyzer.analyzeFrontPhoto("key", "abc", "hu", AiModelConfig.LITE_MODEL_ID)
        val extraction = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.barcode.domain.FrontPhotoExtraction, BarcodeAiError>>(result).data
        assertEquals("Kefir", extraction.productName)
        assertNull(extraction.brand)
        assertNull(extraction.packageWeightG)
        assertEquals(ProductUnit.G, extraction.unit)
    }
}
