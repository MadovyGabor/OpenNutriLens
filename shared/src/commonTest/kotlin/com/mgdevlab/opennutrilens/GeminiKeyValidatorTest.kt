package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.settings.data.KtorGeminiKeyValidator
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyTestResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class GeminiKeyValidatorTest {

    @Test
    fun blankKeyReturnsBlankKeyWithoutHttpCall() = runTest {
        var called = false
        val client = HttpClient(
            MockEngine {
                called = true
                respond("", HttpStatusCode.OK)
            },
        )
        val validator = KtorGeminiKeyValidator(client)

        val result = validator.testApiKey("   ", AiModelTier.FAST)

        assertEquals(GeminiKeyTestResult.BlankKey, result)
        assertFalse(called)
    }

    @Test
    fun fastAndComplexTiersUseExpectedModelIdsAndHeaderOnly() = runTest {
        val capturedUrls = mutableListOf<String>()
        val capturedHeaders = mutableListOf<String?>()
        val client = HttpClient(
            MockEngine { request ->
                capturedUrls.add(request.url.toString())
                capturedHeaders.add(request.headers["x-goog-api-key"])
                respond("{}", HttpStatusCode.OK)
            },
        )
        val validator = KtorGeminiKeyValidator(client)

        val fastResult = validator.testApiKey("  secret-key-1  ", AiModelTier.FAST)
        val complexResult = validator.testApiKey("secret-key-2", AiModelTier.COMPLEX)

        assertEquals(GeminiKeyTestResult.Valid, fastResult)
        assertEquals(GeminiKeyTestResult.Valid, complexResult)
        assertTrue(capturedUrls[0].endsWith("/models/${AiModelConfig.FAST_MODEL_ID}"))
        assertTrue(capturedUrls[1].endsWith("/models/${AiModelConfig.COMPLEX_MODEL_ID}"))
        assertFalse(capturedUrls[0].contains("secret-key-1"))
        assertFalse(capturedUrls[1].contains("secret-key-2"))
        assertEquals("secret-key-1", capturedHeaders[0])
        assertEquals("secret-key-2", capturedHeaders[1])
    }

    @Test
    fun modelIdOverrideReplacesDefaultTierModelInUrl() = runTest {
        var capturedUrl = ""
        val client = HttpClient(
            MockEngine { request ->
                capturedUrl = request.url.toString()
                respond("{}", HttpStatusCode.OK)
            },
        )
        val validator = KtorGeminiKeyValidator(client)

        val result = validator.testApiKey(
            apiKey = "secret-key",
            modelTier = AiModelTier.FAST,
            modelIdOverride = "gemini-2.5-flash-lite",
        )

        assertEquals(GeminiKeyTestResult.Valid, result)
        assertTrue(capturedUrl.endsWith("/models/gemini-2.5-flash-lite"))
    }

    @Test
    fun mapsHttpStatusesAndNetworkErrorsAccurately() = runTest {
        suspend fun testStatus(status: HttpStatusCode): GeminiKeyTestResult {
            val client = HttpClient(MockEngine { respond("{}", status) })
            return KtorGeminiKeyValidator(client).testApiKey("valid-looking-key", AiModelTier.FAST)
        }

        assertEquals(GeminiKeyTestResult.Valid, testStatus(HttpStatusCode.OK))
        assertEquals(GeminiKeyTestResult.InvalidKey, testStatus(HttpStatusCode.BadRequest))
        assertEquals(GeminiKeyTestResult.InvalidKey, testStatus(HttpStatusCode.Unauthorized))
        assertEquals(GeminiKeyTestResult.InvalidKey, testStatus(HttpStatusCode.Forbidden))
        assertEquals(GeminiKeyTestResult.RateLimited, testStatus(HttpStatusCode.TooManyRequests))
        assertEquals(GeminiKeyTestResult.ServerError(500), testStatus(HttpStatusCode.InternalServerError))

        val failingClient = HttpClient(
            MockEngine {
                throw IOException("Offline")
            },
        )
        assertEquals(
            GeminiKeyTestResult.NetworkError,
            KtorGeminiKeyValidator(failingClient).testApiKey("key", AiModelTier.FAST),
        )
    }
}
