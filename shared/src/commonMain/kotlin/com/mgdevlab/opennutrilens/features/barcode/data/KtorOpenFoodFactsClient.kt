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
            val response = withContext(Dispatchers.Default) {
                withTimeout(lookupTimeoutMillis) {
                    httpClient.get(url) {
                        header(HttpHeaders.UserAgent, USER_AGENT)
                        parameter("fields", FIELDS)
                        if (hasHttpTimeoutPlugin) {
                            timeout {
                                requestTimeoutMillis = lookupTimeoutMillis
                                socketTimeoutMillis = lookupTimeoutMillis
                            }
                        }
                    }
                }
            }

            val rawBody = response.bodyAsText()
            when (val status = response.status.value) {
                in 200..299 -> parseBarcodeResponse(rawBody, cleanBarcode, languageTag)
                404 -> OperationResult.Error(OpenFoodFactsError.NotFound)
                429 -> OperationResult.Error(OpenFoodFactsError.RateLimited)
                else -> OperationResult.Error(OpenFoodFactsError.ServerError(status))
            }
        } catch (_: TimeoutCancellationException) {
            OperationResult.Error(OpenFoodFactsError.Timeout)
        } catch (_: HttpRequestTimeoutException) {
            OperationResult.Error(OpenFoodFactsError.Timeout)
        } catch (_: SerializationException) {
            OperationResult.Error(OpenFoodFactsError.MalformedResponse)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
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
        val url = "$BASE_URL/cgi/search.pl"
        val lc = OpenFoodFactsParser.resolveLanguageCode(languageTag)
        val hasHttpTimeoutPlugin = httpClient.pluginOrNull(HttpTimeout) != null

        return try {
            val response = withContext(Dispatchers.Default) {
                withTimeout(searchTimeoutMillis) {
                    httpClient.get(url) {
                        header(HttpHeaders.UserAgent, USER_AGENT)
                        parameter("search_terms", cleanQuery)
                        parameter("search_simple", 1)
                        parameter("action", "process")
                        parameter("json", 1)
                        parameter("page_size", pageSize)
                        parameter("lc", lc)
                        parameter("fields", FIELDS)
                        if (hasHttpTimeoutPlugin) {
                            timeout {
                                requestTimeoutMillis = searchTimeoutMillis
                                socketTimeoutMillis = searchTimeoutMillis
                            }
                        }
                    }
                }
            }

            val rawBody = response.bodyAsText()
            when (val status = response.status.value) {
                in 200..299 -> parseSearchResponse(rawBody, languageTag)
                429 -> OperationResult.Error(OpenFoodFactsError.RateLimited)
                else -> OperationResult.Error(OpenFoodFactsError.ServerError(status))
            }
        } catch (_: TimeoutCancellationException) {
            OperationResult.Error(OpenFoodFactsError.Timeout)
        } catch (_: HttpRequestTimeoutException) {
            OperationResult.Error(OpenFoodFactsError.Timeout)
        } catch (_: SerializationException) {
            OperationResult.Error(OpenFoodFactsError.MalformedResponse)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (throwable: Throwable) {
            if (throwable.isTimeoutError()) {
                OperationResult.Error(OpenFoodFactsError.Timeout)
            } else {
                OperationResult.Error(OpenFoodFactsError.OfflineOrNetwork)
            }
        }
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
        const val USER_AGENT = "OpenNutriLens/1.0 (https://github.com/mgdevlab/OpenNutriLens; Android)"
        const val FIELDS = "code,product_name,product_name_hu,product_name_sk,product_name_en,brands,nutriments,serving_quantity,serving_quantity_unit,serving_size,product_quantity,product_quantity_unit,quantity,image_front_small_url,image_small_url,image_front_url,image_url,countries_tags"
        private const val DEFAULT_LOOKUP_TIMEOUT_MILLIS = 15_000L
        private const val DEFAULT_SEARCH_TIMEOUT_MILLIS = 12_000L
    }
}
