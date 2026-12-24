package com.mgdevlab.opennutrilens.features.ailogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.flow.first

/**
 * Validates input, resolves the stored Gemini API key & active model tier/override, encodes any
 * attached photo as Base64 JPEG, and invokes [GeminiMealAnalyzer.analyzeMeal].
 */
@OptIn(ExperimentalEncodingApi::class)
class AnalyzeMealUseCase(
    private val geminiKeyRepository: GeminiKeyRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val mealPhotoStorage: MealPhotoStorage,
    private val geminiMealAnalyzer: GeminiMealAnalyzer,
) {
    suspend operator fun invoke(
        promptText: String?,
        photoRelativePath: String?,
        languageTag: String,
        overrideTier: AiModelTier? = null,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError> {
        val cleanedPrompt = promptText?.trim()?.ifEmpty { null }
        val cleanedPhotoPath = photoRelativePath?.trim()?.ifEmpty { null }
        if (cleanedPhotoPath == null && cleanedPrompt == null) {
            return OperationResult.Error(AiLoggerError.EmptyInput)
        }

        val apiKey = geminiKeyRepository.getApiKey()?.trim()
        if (apiKey.isNullOrEmpty()) {
            return OperationResult.Error(AiLoggerError.MissingApiKey)
        }

        val prefs = runCatching {
            appPreferencesRepository.observePreferences().first()
        }.getOrDefault(AppPreferences())

        val targetTier = overrideTier ?: prefs.aiModelTier
        val modelId = AiModelConfig.modelIdFor(
            tier = targetTier,
            fastOverride = prefs.fastModelIdOverride,
            complexOverride = prefs.complexModelIdOverride,
            liteOverride = prefs.liteModelIdOverride,
        )

        val photoBase64 = if (cleanedPhotoPath != null) {
            mealPhotoStorage.readBytes(cleanedPhotoPath)?.let { Base64.encode(it) }
        } else {
            null
        }

        if (photoBase64 == null && cleanedPrompt == null) {
            return OperationResult.Error(AiLoggerError.EmptyInput)
        }

        val request = AiMealAnalysisRequest(
            promptText = cleanedPrompt,
            photoJpegBase64 = photoBase64,
            languageTag = languageTag,
            modelTier = targetTier,
            modelId = modelId,
        )
        return geminiMealAnalyzer.analyzeMeal(apiKey = apiKey, request = request)
    }
}
