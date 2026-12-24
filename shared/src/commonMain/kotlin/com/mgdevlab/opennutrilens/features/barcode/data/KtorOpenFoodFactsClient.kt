package com.mgdevlab.opennutrilens.features.barcode.data

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsError
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Ktor implementation of [OpenFoodFactsClient] calling Open Food Facts v2 barcode lookup and
 * `cgi/search.pl` text search with a descriptive `User-Agent` header.
 */
class KtorOpenFoodFactsClient(
    private val httpClient: HttpClient,
    private val json: Json,
    private val clock: Clock = Clock.System,
    private val lookupTimeoutMillis: Long = DEFAULT_LOOKUP_TIMEOUT_MILLIS,
    private val searchTimeoutMillis: Long = DEFAULT_SEARCH_TIMEOUT_MILLIS,
    private val searchRetryCount: Int = DEFAULT_SEARCH_RETRY_COUNT,
    private val retryDelayMillis: Long = DEFAULT_RETRY_DELAY_MILLIS,
) : OpenFoodFactsClient {

    override suspend fun fetchByBarcode(
        barcode: String,
        languageTag: String,
    ): OperationResult<CachedProduct, OpenFoodFactsError> {
        val cleanBarcode = barcode.trim()
        if (cleanBarcode.isEmpty()) {
            return OperationResult.Error(OpenFoodFactsError.NotFound)
        }
        val url = "$BASE_URL/api/v2/product/$cleanBarcode.json"
        val hasHttpTimeoutPlugin = httpClient.pluginOrNull(HttpTimeout) != null

        return try {
            val (status, rawBody) = withContext(Dispatchers.Default) {
                withTimeout(lookupTimeoutMillis) {
                    val response = httpClient.get(url) {
                        header(HttpHeaders.UserAgent, USER_AGENT)
                        parameter("fields", FIELDS)
                        if (hasHttpTimeoutPlugin) {
                            timeout {
                                requestTimeoutMillis = lookupTimeoutMillis
                                socketTimeoutMillis = lookupTimeoutMillis
                            }
                        }
                    }
                    response.status.value to response.bodyAsText()
                }
            }

            when (status) {
                in 200..299 -> parseBarcodeResponse(rawBody, cleanBarcode, languageTag)
                404 -> OperationResult.Error(OpenFoodFactsError.NotFound)
                429 -> {
                    println("OpenFoodFactsClient: fetchByBarcode rate limited (HTTP 429)")
                    OperationResult.Error(OpenFoodFactsError.RateLimited)
                }
                else -> {
                    println("OpenFoodFactsClient: fetchByBarcode failed with HTTP $status")
                    OperationResult.Error(OpenFoodFactsError.ServerError(status))
                }
            }
        } catch (_: TimeoutCancellationException) {
            println("OpenFoodFactsClient: fetchByBarcode timed out after ${lookupTimeoutMillis}ms")
            OperationResult.Error(OpenFoodFactsError.Timeout)
        } catch (_: HttpRequestTimeoutException) {
            println("OpenFoodFactsClient: fetchByBarcode HTTP timeout after ${lookupTimeoutMillis}ms")
            OperationResult.Error(OpenFoodFactsError.Timeout)
        } catch (serialization: SerializationException) {
            println("OpenFoodFactsClient: fetchByBarcode malformed response: ${serialization.message}")
            OperationResult.Error(OpenFoodFactsError.MalformedResponse)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            currentCoroutineContext().ensureActive()
            println("OpenFoodFactsClient: fetchByBarcode failed: ${throwable::class.simpleName}: ${throwable.message}")
            if (throwable.isTimeoutError()) {
                OperationResult.Error(OpenFoodFactsError.Timeout)
            } else {
                OperationResult.Error(OpenFoodFactsError.OfflineOrNetwork)
            }
        }
    }

    override suspend fun searchProducts(
        query: String,
        languageTag: String,
        pageSize: Int,
    ): OperationResult<List<CachedProduct>, OpenFoodFactsError> {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) {
            return OperationResult.Success(emptyList())
        }
        val lc = OpenFoodFactsParser.resolveLanguageCode(languageTag)

        return when (
            val localizedResult = executeSearchRequest(
                cleanQuery = cleanQuery,
                languageTag = languageTag,
                langsParam = lc,
                pageSize = pageSize,
            )
        ) {
            is OperationResult.Success -> {
                if (localizedResult.data.isEmpty()) {
                    when (
                        val globalResult = executeSearchRequest(
                            cleanQuery = cleanQuery,
                            languageTag = languageTag,
                            langsParam = null,
                            pageSize = pageSize,
                        )
                    ) {
                        is OperationResult.Success -> globalResult
                        is OperationResult.Error -> localizedResult
                    }
                } else {
                    localizedResult
                }
            }
            is OperationResult.Error -> localizedResult
        }
    }

    private suspend fun executeSearchRequest(
        cleanQuery: String,
        languageTag: String,
        langsParam: String?,
        pageSize: Int,
    ): OperationResult<List<CachedProduct>, OpenFoodFactsError> {
        val url = "$SEARCH_BASE_URL/search"
        val hasHttpTimeoutPlugin = httpClient.pluginOrNull(HttpTimeout) != null
        val maxAttempts = 1 + searchRetryCount.coerceAtLeast(0)
        var lastError: OpenFoodFactsError = OpenFoodFactsError.OfflineOrNetwork

        for (attempt in 1..maxAttempts) {
            currentCoroutineContext().ensureActive()
            val attemptResult = try {
                val (status, rawBody) = withContext(Dispatchers.Default) {
                    withTimeout(searchTimeoutMillis) {
                        val response = httpClient.get(url) {
                            header(HttpHeaders.UserAgent, USER_AGENT)
                            parameter("q", cleanQuery)
                            if (langsParam != null) {
                                parameter("langs", langsParam)
                            }
                            parameter("page_size", pageSize)
                            parameter("fields", FIELDS)
                            if (hasHttpTimeoutPlugin) {
                                timeout {
                                    requestTimeoutMillis = searchTimeoutMillis
                                    socketTimeoutMillis = searchTimeoutMillis
                                }
                            }
                        }
                        response.status.value to response.bodyAsText()
                    }
                }

                when (status) {
                    in 200..299 -> parseSearchResponse(rawBody, languageTag)
                    429 -> {
                        println("OpenFoodFactsClient: searchProducts rate limited (HTTP 429)")
                        OperationResult.Error(OpenFoodFactsError.RateLimited)
                    }
                    else -> {
                        println("OpenFoodFactsClient: searchProducts failed with HTTP $status (attempt $attempt/$maxAttempts)")
                        OperationResult.Error(OpenFoodFactsError.ServerError(status))
                    }
                }
            } catch (_: TimeoutCancellationException) {
                println("OpenFoodFactsClient: searchProducts timed out after ${searchTimeoutMillis}ms (attempt $attempt/$maxAttempts)")
                OperationResult.Error(OpenFoodFactsError.Timeout)
            } catch (_: HttpRequestTimeoutException) {
                println("OpenFoodFactsClient: searchProducts HTTP timeout after ${searchTimeoutMillis}ms (attempt $attempt/$maxAttempts)")
                OperationResult.Error(OpenFoodFactsError.Timeout)
            } catch (serialization: SerializationException) {
                println("OpenFoodFactsClient: searchProducts malformed response: ${serialization.message}")
                OperationResult.Error(OpenFoodFactsError.MalformedResponse)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (throwable: Throwable) {
                currentCoroutineContext().ensureActive()
                println("OpenFoodFactsClient: searchProducts failed (attempt $attempt/$maxAttempts): ${throwable::class.simpleName}: ${throwable.message}")
                if (throwable.isTimeoutError()) {
                    OperationResult.Error(OpenFoodFactsError.Timeout)
                } else {
                    OperationResult.Error(OpenFoodFactsError.OfflineOrNetwork)
                }
            }

            when (attemptResult) {
                is OperationResult.Success -> return attemptResult
                is OperationResult.Error -> {
                    lastError = attemptResult.error
                    val isRetryable = lastError is OpenFoodFactsError.Timeout ||
                        lastError is OpenFoodFactsError.OfflineOrNetwork ||
                        (lastError is OpenFoodFactsError.ServerError && lastError.statusCode in RETRYABLE_HTTP_STATUSES)
                    if (!isRetryable || attempt >= maxAttempts) {
                        return attemptResult
                    }
                    currentCoroutineContext().ensureActive()
                    if (retryDelayMillis > 0L) {
                        delay(retryDelayMillis)
                    }
                }
            }
        }

        return OperationResult.Error(lastError)
    }

    private fun parseBarcodeResponse(
        rawBody: String,
        barcode: String,
        languageTag: String,
    ): OperationResult<CachedProduct, OpenFoodFactsError> {
        val dto = try {
            json.decodeFromString<OffBarcodeResponse>(rawBody)
        } catch (_: SerializationException) {
            return OperationResult.Error(OpenFoodFactsError.MalformedResponse)
        }

        if (dto.status != 1 || dto.product == null) {
            return OperationResult.Error(OpenFoodFactsError.NotFound)
        }

        val parsed = OpenFoodFactsParser.parseProduct(
            dto = dto.product,
            fallbackBarcode = dto.code ?: barcode,
            languageTag = languageTag,
            nowEpochMs = clock.now().toEpochMilliseconds(),
        ) ?: return OperationResult.Error(OpenFoodFactsError.IncompleteNutrition)

        return OperationResult.Success(parsed)
    }

    private fun parseSearchResponse(
        rawBody: String,
        languageTag: String,
    ): OperationResult<List<CachedProduct>, OpenFoodFactsError> {
        val dto = try {
            json.decodeFromString<OffSearchResponse>(rawBody)
        } catch (_: SerializationException) {
            return OperationResult.Error(OpenFoodFactsError.MalformedResponse)
        }

        val products = OpenFoodFactsParser.parseSearchResults(
            response = dto,
            languageTag = languageTag,
            nowEpochMs = clock.now().toEpochMilliseconds(),
        )
        return OperationResult.Success(products)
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

    companion object {
        const val BASE_URL = "https://world.openfoodfacts.org"
        const val SEARCH_BASE_URL = "https://search.openfoodfacts.org"
        const val USER_AGENT = "OpenNutriLens/1.0 (https://github.com/mgdevlab/OpenNutriLens; Android)"
        const val FIELDS = "code,product_name,product_name_hu,product_name_sk,product_name_en,brands,nutriments,serving_quantity,serving_quantity_unit,serving_size,product_quantity,product_quantity_unit,quantity,image_front_small_url,image_small_url,image_front_url,image_url,countries_tags"
        private val RETRYABLE_HTTP_STATUSES = setOf(502, 503, 504)
        private const val DEFAULT_LOOKUP_TIMEOUT_MILLIS = 15_000L
        private const val DEFAULT_SEARCH_TIMEOUT_MILLIS = 20_000L
        private const val DEFAULT_SEARCH_RETRY_COUNT = 1
        private const val DEFAULT_RETRY_DELAY_MILLIS = 300L
    }
}
