package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.barcode.data.KtorOpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsError
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

@OptIn(ExperimentalCoroutinesApi::class)
class KtorOpenFoodFactsClientTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-06-17T12:00:00Z")
    }

    @Test
    fun fetchByBarcodeParsesLocaleNameKjConversionMlAndWeights() = runTest {
        var capturedUserAgent: String? = null
        var capturedFields: String? = null
        val engine = MockEngine { request ->
            capturedUserAgent = request.headers[HttpHeaders.UserAgent]
            capturedFields = request.url.parameters["fields"]
            respond(
                content = """
                    {
                      "status": 1,
                      "code": "5991234567890",
                      "product": {
                        "code": "5991234567890",
                        "product_name": "Default Drink",
                        "product_name_hu": "Mizo Kakaó",
                        "brands": "Mizo, Bonafarm",
                        "quantity": "0.5 l",
                        "serving_size": "250 ml",
                        "image_front_small_url": "https://images.openfoodfacts.org/mizo.jpg",
                        "nutriments": {
                          "energy-kj_100g": "293",
                          "proteins_100g": "3,2",
                          "carbohydrates_100g": 10.5,
                          "fat_100g": "1.5"
                        }
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = KtorOpenFoodFactsClient(HttpClient(engine), json, clock)
        val result = client.fetchByBarcode("5991234567890", "hu-HU")

        assertEquals(KtorOpenFoodFactsClient.USER_AGENT, capturedUserAgent)
        assertTrue(!capturedFields.isNullOrBlank())
        val product = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct, OpenFoodFactsError>>(result).data
        assertEquals("Mizo Kakaó", product.productName)
        assertEquals("Mizo", product.brand)
        assertEquals(ProductUnit.ML, product.unit)
        assertEquals(500.0, product.packageWeightG)
        assertEquals(250.0, product.servingWeightG)
        assertEquals(70.0, product.caloriesPer100g)
        assertEquals(3.2, product.proteinPer100g)
        assertEquals(10.5, product.carbsPer100g)
        assertEquals(1.5, product.fatPer100g)
        assertEquals("https://images.openfoodfacts.org/mizo.jpg", product.imageUrl)
    }

    @Test
    fun fetchByBarcodeAcceptsZeroCaloriesAndDetectsIncompleteNutrition() = runTest {
        val zeroEngine = MockEngine {
            respond(
                content = """
                    {
                      "status": 1,
                      "product": {
                        "code": "111",
                        "product_name": "Sparkling Water",
                        "nutriments": {
                          "energy-kcal_100g": 0,
                          "proteins_100g": 0,
                          "carbohydrates_100g": 0,
                          "fat_100g": 0
                        }
                      }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val zeroClient = KtorOpenFoodFactsClient(HttpClient(zeroEngine), json, clock)
        assertIs<OperationResult.Success<*, *>>(zeroClient.fetchByBarcode("111", "en"))

        val incompleteEngine = MockEngine {
            respond(
                content = """{ "status": 1, "product": { "code": "222", "product_name": "Empty Item", "nutriments": {} } }""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val incompleteClient = KtorOpenFoodFactsClient(HttpClient(incompleteEngine), json, clock)
        assertEquals(
            OpenFoodFactsError.IncompleteNutrition,
            assertIs<OperationResult.Error<*, *>>(incompleteClient.fetchByBarcode("222", "en")).error,
        )
    }

    @Test
    fun fetchByBarcodeMapsNotFoundRateLimitAndServerErrors() = runTest {
        val engine404 = MockEngine { respond("", HttpStatusCode.NotFound) }
        assertEquals(
            OpenFoodFactsError.NotFound,
            assertIs<OperationResult.Error<*, *>>(
                KtorOpenFoodFactsClient(HttpClient(engine404), json, clock).fetchByBarcode("123", "en"),
            ).error,
        )

        val engine429 = MockEngine { respond("", HttpStatusCode.TooManyRequests) }
        assertEquals(
            OpenFoodFactsError.RateLimited,
            assertIs<OperationResult.Error<*, *>>(
                KtorOpenFoodFactsClient(HttpClient(engine429), json, clock).fetchByBarcode("123", "en"),
            ).error,
        )

        val engine500 = MockEngine { respond("", HttpStatusCode.InternalServerError) }
        assertEquals(
            OpenFoodFactsError.ServerError(500),
            assertIs<OperationResult.Error<*, *>>(
                KtorOpenFoodFactsClient(HttpClient(engine500), json, clock).fetchByBarcode("123", "en"),
            ).error,
        )
    }

    @Test
    fun searchProductsFiltersIncompleteDeduplicatesAndBoostsLocale() = runTest {
        val engine = MockEngine { request ->
            assertEquals("search.openfoodfacts.org", request.url.host)
            assertEquals("/search", request.url.encodedPath)
            assertEquals("jogurt", request.url.parameters["q"])
            assertEquals("sk", request.url.parameters["langs"])
            assertTrue(!request.url.parameters["fields"].isNullOrBlank())
            assertEquals(KtorOpenFoodFactsClient.USER_AGENT, request.headers[HttpHeaders.UserAgent])
            respond(
                content = """
                    {
                      "count": 4,
                      "hits": [
                        {
                          "code": "100",
                          "product_name": "Global Yogurt",
                          "brands": ["xx:GlobalBrand"],
                          "nutriments": { "energy-kcal_100g": 60 }
                        },
                        {
                          "code": "200",
                          "product_name": "Incomplete Yogurt",
                          "nutriments": {}
                        },
                        {
                          "code": "300",
                          "product_name_sk": "Biely jogurt",
                          "brands": ["xx:Mizo"],
                          "countries_tags": ["en:slovakia"],
                          "nutriments": { "energy-kcal_100g": 65 }
                        },
                        {
                          "code": "300",
                          "product_name_sk": "Duplicate",
                          "nutriments": { "energy-kcal_100g": 65 }
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = KtorOpenFoodFactsClient(HttpClient(engine), json, clock)
        val result = assertIs<OperationResult.Success<List<com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct>, OpenFoodFactsError>>(
            client.searchProducts("jogurt", "sk", 20),
        )
        val list = result.data
        assertEquals(listOf("300", "100"), list.map { it.barcode })
        assertEquals(listOf("Mizo", "GlobalBrand"), list.map { it.brand })
    }

    @Test
    fun searchProductsRetriesTransientFailureOnceAndSucceeds() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts++
            if (attempts == 1) {
                throw RuntimeException("Transient TLS reset")
            }
            respond(
                content = """
                    {
                      "count": 1,
                      "hits": [
                        {
                          "code": "500",
                          "product_name": "Kefir",
                          "nutriments": { "energy-kcal_100g": 52 }
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = KtorOpenFoodFactsClient(
            httpClient = HttpClient(engine),
            json = json,
            clock = clock,
            searchRetryCount = 1,
            retryDelayMillis = 0L,
        )
        val result = assertIs<OperationResult.Success<List<com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct>, OpenFoodFactsError>>(
            client.searchProducts("kefir", "hu", 20),
        )
        assertEquals(2, attempts)
        assertEquals(listOf("500"), result.data.map { it.barcode })
    }

    @Test
    fun searchProductsRetriesHttp503OnceAndSucceeds() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts++
            if (attempts == 1) {
                respond("", HttpStatusCode.ServiceUnavailable)
            } else {
                respond(
                    content = """
                        {
                          "count": 1,
                          "hits": [
                            {
                              "code": "5998200460197",
                              "product_name_hu": "Mizo Kakaó",
                              "brands": ["xx:Mizo"],
                              "nutriments": { "energy-kcal_100g": 64 }
                            }
                          ]
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        }
        val client = KtorOpenFoodFactsClient(
            httpClient = HttpClient(engine),
            json = json,
            clock = clock,
            searchRetryCount = 1,
            retryDelayMillis = 0L,
        )
        val result = assertIs<OperationResult.Success<List<com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct>, OpenFoodFactsError>>(
            client.searchProducts("mizo", "hu", 20),
        )
        assertEquals(2, attempts)
        assertEquals("Mizo", result.data.first().brand)
    }

    @Test
    fun searchProductsFallsBackToGlobalSearchWhenLocalizedResultsAreEmpty() = runTest {
        val requestedLangs = mutableListOf<String?>()
        val engine = MockEngine { request ->
            val langs = request.url.parameters["langs"]
            requestedLangs.add(langs)
            val body = if (langs != null) {
                """{ "count": 0, "hits": [] }"""
            } else {
                """
                    {
                      "count": 1,
                      "hits": [
                        {
                          "code": "9001",
                          "product_name": "Global Match",
                          "brands": ["en:GlobalCo"],
                          "nutriments": { "energy-kcal_100g": 120 }
                        }
                      ]
                    }
                """.trimIndent()
            }
            respond(
                content = body,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val client = KtorOpenFoodFactsClient(HttpClient(engine), json, clock)
        val result = assertIs<OperationResult.Success<List<com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct>, OpenFoodFactsError>>(
            client.searchProducts("exotic snack", "hu", 20),
        )
        assertEquals(listOf("hu", null), requestedLangs)
        assertEquals(listOf("9001"), result.data.map { it.barcode })
        assertEquals("GlobalCo", result.data.first().brand)
    }

    @Test
    fun searchProductsMapsExhaustedTimeoutToTimeoutError() = runTest {
        var attempts = 0
        val engine = MockEngine {
            attempts++
            throw RuntimeException("connect timed out", java.net.SocketTimeoutException("timeout"))
        }
        val client = KtorOpenFoodFactsClient(
            httpClient = HttpClient(engine),
            json = json,
            clock = clock,
            searchRetryCount = 1,
            retryDelayMillis = 0L,
        )
        val error = assertIs<OperationResult.Error<*, OpenFoodFactsError>>(
            client.searchProducts("kefir", "hu", 20),
        ).error
        assertEquals(2, attempts)
        assertEquals(OpenFoodFactsError.Timeout, error)
    }

    @Test
    fun searchProductsPropagatesCancellationInsteadOfOfflineError() = runTest {
        val gate = CompletableDeferred<Unit>()
        var observedResult: OperationResult<List<com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct>, OpenFoodFactsError>? = null
        val engine = MockEngine {
            gate.await()
            throw RuntimeException("Canceled")
        }
        val client = KtorOpenFoodFactsClient(
            httpClient = HttpClient(engine),
            json = json,
            clock = clock,
            searchRetryCount = 1,
            retryDelayMillis = 0L,
        )
        val job = launch {
            observedResult = client.searchProducts("kefir", "hu", 20)
        }
        runCurrent()
        job.cancel("User kept typing")
        gate.complete(Unit)
        job.join()

        assertTrue(job.isCancelled)
        assertEquals(null, observedResult)
    }
}
