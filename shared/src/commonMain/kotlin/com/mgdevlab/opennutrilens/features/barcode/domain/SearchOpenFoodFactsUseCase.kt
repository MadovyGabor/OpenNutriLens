package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult

/**
 * Performs locale-aware Open Food Facts online text search for queries of at least 3 characters.
 */
class SearchOpenFoodFactsUseCase(
    private val openFoodFactsClient: OpenFoodFactsClient,
) {
    suspend operator fun invoke(
        query: String,
        languageTag: String,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): OperationResult<List<CachedProduct>, OpenFoodFactsError> {
        val trimmed = query.trim()
        if (trimmed.length < MIN_QUERY_LENGTH) {
            return OperationResult.Success(emptyList())
        }
        return openFoodFactsClient.searchProducts(
            query = trimmed,
            languageTag = languageTag,
            pageSize = pageSize,
        )
    }

    companion object {
        const val MIN_QUERY_LENGTH = 3
        const val DEFAULT_PAGE_SIZE = 20
    }
}
