package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.features.settings.data.KtorGeminiModelCatalogFetcher
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiModelsFetchResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

class GeminiModelCatalogFetcherTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun blankKeyReturnsBlankKeyWithoutHttpCall() = runTest {
        var called = false
        val client = HttpClient(
            MockEngine {
                called = true
                respond("{}", HttpStatusCode.OK)
            },
        )
        val fetcher = KtorGeminiModelCatalogFetcher(client, json)

        val result = fetcher.fetchAvailableModels("   ")

        assertEquals(GeminiModelsFetchResult.BlankKey, result)
        assertFalse(called)
    }

    @Test
    fun filtersDeduplicatesAndSortsGeminiGenerateContentModelsWithHeaderOnly() = runTest {
        var capturedUrl = ""
        var capturedHeader: String? = null
        val payload = """
            {
              "models": [
                {
                  "name": "models/gemini-2.0-flash",
                  "displayName": "Gemini 2.0 Flash",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/gemini-2.5-flash-lite",
                  "displayName": "Gemini 2.5 Flash-Lite",
                  "supportedGenerationMethods": ["generateContent", "countTokens"]
                },
                {
                  "name": "models/gemini-2.5-flash-lite",
                  "displayName": "Duplicate Entry",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/text-embedding-004",
                  "displayName": "Embedding",
                  "supportedGenerationMethods": ["embedContent"]
                },
                {
                  "name": "models/imagen-3.0-generate-002",
                  "displayName": "Imagen 3",
                  "supportedGenerationMethods": ["generateContent"]
                }
              ]
            }
        """.trimIndent()

        val client = HttpClient(
            MockEngine { request ->
                capturedUrl = request.url.toString()
                capturedHeader = request.headers["x-goog-api-key"]
                respond(
                    content = payload,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            },
        )
        val fetcher = KtorGeminiModelCatalogFetcher(client, json)

        val result = fetcher.fetchAvailableModels("  secret-api-key  ")

        assertTrue(result is GeminiModelsFetchResult.Success)
        assertEquals(listOf("gemini-2.5-flash-lite", "gemini-2.0-flash"), result.models.map { it.id })
        assertEquals("Gemini 2.5 Flash-Lite", result.models.first().displayName)
        assertEquals("secret-api-key", capturedHeader)
        assertFalse(capturedUrl.contains("secret-api-key"))
        assertTrue(capturedUrl.endsWith("/v1beta/models"))
    }

    @Test
    fun emptyModelsReturnsEmptySuccess() = runTest {
        val client = HttpClient(
            MockEngine {
                respond("""{"models": []}""", HttpStatusCode.OK)
            },
        )
        val result = KtorGeminiModelCatalogFetcher(client, json).fetchAvailableModels("valid-key")
        assertEquals(GeminiModelsFetchResult.Success(emptyList()), result)
    }

    @Test
    fun mapsHttpErrorsAndNetworkFailures() = runTest {
        suspend fun fetchWithStatus(status: HttpStatusCode): GeminiModelsFetchResult {
            val client = HttpClient(MockEngine { respond("{}", status) })
            return KtorGeminiModelCatalogFetcher(client, json).fetchAvailableModels("key")
        }

        assertEquals(GeminiModelsFetchResult.InvalidKey, fetchWithStatus(HttpStatusCode.BadRequest))
        assertEquals(GeminiModelsFetchResult.InvalidKey, fetchWithStatus(HttpStatusCode.Unauthorized))
        assertEquals(GeminiModelsFetchResult.InvalidKey, fetchWithStatus(HttpStatusCode.Forbidden))
        assertEquals(GeminiModelsFetchResult.RateLimited, fetchWithStatus(HttpStatusCode.TooManyRequests))
        assertEquals(GeminiModelsFetchResult.ServerError(500), fetchWithStatus(HttpStatusCode.InternalServerError))

        val failingClient = HttpClient(MockEngine { throw IOException("Offline") })
        assertEquals(
            GeminiModelsFetchResult.NetworkError,
            KtorGeminiModelCatalogFetcher(failingClient, json).fetchAvailableModels("key"),
        )
    }
}
