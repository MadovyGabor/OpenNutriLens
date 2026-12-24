package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult

/** Domain port for querying Open Food Facts v2 barcode lookup and text search. */
interface OpenFoodFactsClient {
    suspend fun fetchByBarcode(
        barcode: String,
        languageTag: String,
    ): OperationResult<CachedProduct, OpenFoodFactsError>

    suspend fun searchProducts(
        query: String,
        languageTag: String,
        pageSize: Int = 20,
    ): OperationResult<List<CachedProduct>, OpenFoodFactsError>
}
