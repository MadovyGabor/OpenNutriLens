package com.mgdevlab.opennutrilens.features.settings.domain

import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier

/**
 * Domain contract for testing a BYOK Gemini API key against a lightweight zero-token endpoint.
 */
interface GeminiKeyValidator {
    suspend fun testApiKey(
        apiKey: String,
        modelTier: AiModelTier,
        modelIdOverride: String? = null,
    ): GeminiKeyTestResult
}
