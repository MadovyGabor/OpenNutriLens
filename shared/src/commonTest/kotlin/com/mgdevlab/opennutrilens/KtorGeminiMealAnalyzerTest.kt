package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.ailogger.data.GeminiPromptBuilder
import com.mgdevlab.opennutrilens.features.ailogger.data.KtorGeminiMealAnalyzer
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiEditableItem
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisRequest
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealDraft
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealRefinementRequest
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class KtorGeminiMealAnalyzerTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun createClient(engine: MockEngine): HttpClient = HttpClient(engine) {
        install(ContentNegotiation) {
            json(json)
        }
    }

    @Test
    fun analyzeMealSendsStructuredOutputRequestWithHeaderKeyAndParsesResponse() = runTest {
        var capturedUrl = ""
        var capturedKeyHeader: String? = null
        var capturedBody = ""
        var capturedMethod: HttpMethod? = null

        val mockJsonResponse = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "```json\n{\"mealName\":\"Csirkepörkölt nokedlivel\",\"confidence\":\"high\",\"assumptions\":\"Átlagos adag.\",\"items\":[{\"name\":\"Csirkepörkölt\",\"grams\":200,\"caloriesKcal\":310,\"proteinG\":32,\"carbsG\":8,\"fatG\":16}],\"hiddenFats\":[{\"name\":\"Napraforgóolaj\",\"grams\":10,\"caloriesKcal\":-5,\"proteinG\":0,\"carbsG\":0,\"fatG\":10}]}\n```"
                      }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val engine = MockEngine { request ->
            capturedMethod = request.method
            capturedUrl = request.url.toString()
            capturedKeyHeader = request.headers["x-goog-api-key"]
            capturedBody = request.body.toByteArray().decodeToString()
            respond(
                content = mockJsonResponse,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val analyzer = KtorGeminiMealAnalyzer(createClient(engine), json)
        val result = analyzer.analyzeMeal(
            apiKey = "AIzaSecretTestKey",
            request = AiMealAnalysisRequest(
                promptText = "csirkepörkölt nokedlivel",
                photoJpegBase64 = "ZmFrZWpwZWc=",
                languageTag = "hu",
                modelTier = AiModelTier.FAST,
                modelId = "gemini-flash-latest",
            ),
        )

        assertEquals(HttpMethod.Post, capturedMethod)
        assertEquals("https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent", capturedUrl)
        assertFalse(capturedUrl.contains("AIzaSecretTestKey"))
        assertEquals("AIzaSecretTestKey", capturedKeyHeader)
        assertTrue(capturedBody.contains("application/json"))
        assertTrue(capturedBody.contains("responseSchema"))
        assertTrue(capturedBody.contains("ZmFrZWpwZWc="))
        assertTrue(capturedBody.contains("Hungarian"))

        val success = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisResult, AiLoggerError>>(result)
        val data = success.data
        assertEquals("Csirkepörkölt nokedlivel", data.mealName)
        assertEquals(AiConfidence.HIGH, data.confidence)
        assertEquals("Átlagos adag.", data.assumptions)
        assertEquals(1, data.items.size)
        assertEquals(1, data.hiddenFats.size)
        // Negative calories sanitized to 0.0
        assertEquals(0.0, data.hiddenFats.first().caloriesKcal)
    }

    @Test
    fun refineMealIncludesCurrentDraftAndInstruction() = runTest {
        var capturedBody = ""
        val engine = MockEngine { request ->
            capturedBody = request.body.toByteArray().decodeToString()
            respond(
                content = """
                    {"candidates":[{"content":{"parts":[{"text":"{\"mealName\":\"Rántotta\",\"confidence\":\"high\",\"assumptions\":null,\"items\":[{\"name\":\"Tojás\",\"grams\":150,\"caloriesKcal\":215,\"proteinG\":18,\"carbsG\":1.5,\"fatG\":15}],\"hiddenFats\":[]}"}]}}]}
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }

        val draft = AiMealDraft(
            mealName = "Rántotta",
            confidence = AiConfidence.MEDIUM,
            assumptions = null,
            usedModelTier = AiModelTier.COMPLEX,
            usedModelId = "gemini-pro-latest",
            items = listOf(
                AiEditableItem("1", "Tojás", 100.0, 143.0, 12.0, 1.0, 10.0, 100.0, 143.0, 12.0, 1.0, 10.0, false),
            ),
            hiddenFats = listOf(
                AiEditableItem("2", "Olaj", 10.0, 90.0, 0.0, 0.0, 10.0, 10.0, 90.0, 0.0, 0.0, 10.0, true),
            ),
        )

        val analyzer = KtorGeminiMealAnalyzer(createClient(engine), json)
        val result = analyzer.refineMeal(
            apiKey = "key",
            request = AiMealRefinementRequest(
                currentDraft = draft,
                refinementInstruction = "3 eggs, no oil",
                photoJpegBase64 = null,
                languageTag = "sk",
                modelTier = AiModelTier.COMPLEX,
                modelId = "gemini-pro-latest",
            ),
        )

        assertTrue(capturedBody.contains("3 eggs, no oil"))
        assertTrue(capturedBody.contains("Tojás"))
        assertTrue(capturedBody.contains("Olaj"))
        assertTrue(capturedBody.contains("Slovak"))
        val success = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisResult, AiLoggerError>>(result)
        val data = success.data
        assertEquals(AiModelTier.COMPLEX, data.usedModelTier)
        assertTrue(data.hiddenFats.isEmpty())
    }

    @Test
    fun mapsHttpAndNetworkErrorsAccurately() = runTest {
        val sampleRequest = AiMealAnalysisRequest(
            promptText = "apple",
            photoJpegBase64 = null,
            languageTag = "en",
            modelTier = AiModelTier.FAST,
            modelId = "gemini-flash-latest",
        )

        // 401 -> InvalidApiKey
        val unauthorizedAnalyzer = KtorGeminiMealAnalyzer(
            createClient(MockEngine { respond("unauthorized", HttpStatusCode.Unauthorized) }),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.InvalidApiKey),
            unauthorizedAnalyzer.analyzeMeal("bad", sampleRequest),
        )

        // 403 -> InvalidApiKey
        val forbiddenAnalyzer = KtorGeminiMealAnalyzer(
            createClient(MockEngine { respond("forbidden", HttpStatusCode.Forbidden) }),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.InvalidApiKey),
            forbiddenAnalyzer.analyzeMeal("bad", sampleRequest),
        )

        // 429 -> RateLimited
        val rateLimitedAnalyzer = KtorGeminiMealAnalyzer(
            createClient(MockEngine { respond("rate limited", HttpStatusCode.TooManyRequests) }),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.RateLimited),
            rateLimitedAnalyzer.analyzeMeal("ok", sampleRequest),
        )

        // 500 -> ServerError(500)
        val serverErrAnalyzer = KtorGeminiMealAnalyzer(
            createClient(MockEngine { respond("boom", HttpStatusCode.InternalServerError) }),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.ServerError(500)),
            serverErrAnalyzer.analyzeMeal("ok", sampleRequest),
        )

        // IOException -> OfflineOrNetwork
        val offlineAnalyzer = KtorGeminiMealAnalyzer(
            createClient(MockEngine { throw IOException("No network") }),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.OfflineOrNetwork),
            offlineAnalyzer.analyzeMeal("ok", sampleRequest),
        )

        // Malformed JSON -> MalformedResponse
        val malformedAnalyzer = KtorGeminiMealAnalyzer(
            createClient(
                MockEngine {
                    respond(
                        content = """{"candidates":[{"content":{"parts":[{"text":"not-json"}]}}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                },
            ),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.MalformedResponse),
            malformedAnalyzer.analyzeMeal("ok", sampleRequest),
        )

        // Timeout -> Timeout
        val timeoutAnalyzer = KtorGeminiMealAnalyzer(
            createClient(
                MockEngine {
                    delay(200)
                    respond("{}", HttpStatusCode.OK)
                },
            ),
            json,
            timeoutMillis = 20L,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.Timeout),
            timeoutAnalyzer.analyzeMeal("ok", sampleRequest),
        )

        // HttpRequestTimeoutException -> Timeout (not OfflineOrNetwork)
        val httpTimeoutAnalyzer = KtorGeminiMealAnalyzer(
            createClient(
                MockEngine {
                    throw HttpRequestTimeoutException(
                        url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-pro-latest:generateContent",
                        timeoutMillis = 90_000L,
                    )
                },
            ),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.Timeout),
            httpTimeoutAnalyzer.analyzeMeal(
                "ok",
                sampleRequest.copy(modelTier = AiModelTier.COMPLEX, modelId = "gemini-pro-latest"),
            ),
        )

        // SocketTimeoutException (direct and wrapped) -> Timeout (not OfflineOrNetwork)
        val socketTimeoutAnalyzer = KtorGeminiMealAnalyzer(
            createClient(
                MockEngine {
                    throw IOException("Wrapped timeout", SocketTimeoutException("Read timed out"))
                },
            ),
            json,
        )
        assertEquals(
            OperationResult.Error(AiLoggerError.Timeout),
            socketTimeoutAnalyzer.analyzeMeal(
                "ok",
                sampleRequest.copy(modelTier = AiModelTier.COMPLEX, modelId = "gemini-pro-latest"),
            ),
        )
    }

    @Test
    fun systemInstructionEnforcesShortLocalizedNamesWithoutParentheses() {
        val huPrompt = GeminiPromptBuilder.buildSystemInstruction("hu")
        assertTrue(huPrompt.contains("Hungarian"))
        assertTrue(huPrompt.contains("Tojás"))
        assertTrue(huPrompt.contains("2–4 words"))
        assertTrue(huPrompt.contains("NO parentheses"))
        assertTrue(huPrompt.contains("NO English translations"))

        val skPrompt = GeminiPromptBuilder.buildSystemInstruction("sk")
        assertTrue(skPrompt.contains("Slovak"))
        assertTrue(skPrompt.contains("Vajcia"))

        val enPrompt = GeminiPromptBuilder.buildSystemInstruction("en")
        assertTrue(enPrompt.contains("English"))
        assertTrue(enPrompt.contains("Chicken breast"))

        val huUserPrompt = GeminiPromptBuilder.buildInitialUserPrompt(null, hasPhoto = true, languageTag = "hu")
        assertTrue(huUserPrompt.contains("strictly in Hungarian"))
    }
}
