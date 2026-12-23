package com.mgdevlab.opennutrilens.features.settings.domain

/**
 * Domain contract for fetching available `generateContent`-capable Gemini models using the user's
 * BYOK API key.
 */
interface GeminiModelCatalogFetcher {
    suspend fun fetchAvailableModels(apiKey: String): GeminiModelsFetchResult
}
