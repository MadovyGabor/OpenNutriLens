package com.mgdevlab.opennutrilens.features.settings.domain

import com.mgdevlab.opennutrilens.core.domain.error.Error
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile

/**
 * Aggregated read-only summary displayed on the main Settings tab.
 */
data class SettingsSummary(
    val profile: UserProfile? = null,
    val todayGoals: DailyGoals? = null,
    val aiModelTier: AiModelTier = AiModelTier.FAST,
    val hasGeminiApiKey: Boolean = false,
)

/**
 * Outcome of a lightweight zero-token Gemini API key verification request.
 */
sealed interface GeminiKeyTestResult {
    data object Valid : GeminiKeyTestResult
    data object BlankKey : GeminiKeyTestResult
    data object InvalidKey : GeminiKeyTestResult
    data object RateLimited : GeminiKeyTestResult
    data class ServerError(val statusCode: Int) : GeminiKeyTestResult
    data object NetworkError : GeminiKeyTestResult
}

/**
 * Lightweight descriptor for a `generateContent`-capable Gemini model returned by `/v1beta/models`.
 */
data class GeminiModelInfo(
    val id: String,
    val displayName: String,
    val description: String? = null,
)

/**
 * Outcome of fetching the dynamic Gemini model catalog from `/v1beta/models`.
 */
sealed interface GeminiModelsFetchResult {
    data class Success(val models: List<GeminiModelInfo>) : GeminiModelsFetchResult
    data object BlankKey : GeminiModelsFetchResult
    data object InvalidKey : GeminiModelsFetchResult
    data object RateLimited : GeminiModelsFetchResult
    data class ServerError(val statusCode: Int) : GeminiModelsFetchResult
    data object NetworkError : GeminiModelsFetchResult
}

/**
 * Typed domain errors for Settings persistence and secure key-store operations.
 */
enum class SettingsError : Error {
    INVALID_INPUT,
    SAVE_FAILED,
    KEY_STORE_FAILED,
}
