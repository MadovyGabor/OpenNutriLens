package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.flow.first

/**
 * Orchestrates independent Gemini Lite OCR calls for Step 1 (front packaging) and Step 2
 * (nutrition facts label). Always resolves [AiModelTier.LITE] regardless of the user's meal
 * logger model tier setting.
 */
@OptIn(ExperimentalEncodingApi::class)
class AnalyzeBarcodeLabelUseCase(
    private val geminiKeyRepository: GeminiKeyRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val mealPhotoStorage: MealPhotoStorage,
    private val geminiLabelAnalyzer: GeminiLabelAnalyzer,
) {
    suspend fun analyzeFrontPhoto(
        relativePath: String,
        languageTag: String,
    ): OperationResult<FrontPhotoExtraction, BarcodeAiError> {
        val apiKey = resolveApiKey()
            ?: return OperationResult.Error(BarcodeAiError.MissingApiKey)
        val base64 = readPhotoBase64(relativePath)
            ?: return OperationResult.Error(BarcodeAiError.PhotoReadFailed)
        val modelId = resolveLiteModelId()
        return geminiLabelAnalyzer.analyzeFrontPhoto(
            apiKey = apiKey,
            photoJpegBase64 = base64,
            languageTag = languageTag,
            modelId = modelId,
        )
    }

    suspend fun analyzeNutritionLabel(
        relativePath: String,
        languageTag: String,
    ): OperationResult<NutritionLabelExtraction, BarcodeAiError> {
        val apiKey = resolveApiKey()
            ?: return OperationResult.Error(BarcodeAiError.MissingApiKey)
        val base64 = readPhotoBase64(relativePath)
            ?: return OperationResult.Error(BarcodeAiError.PhotoReadFailed)
        val modelId = resolveLiteModelId()
        return geminiLabelAnalyzer.analyzeNutritionLabel(
            apiKey = apiKey,
            photoJpegBase64 = base64,
            languageTag = languageTag,
            modelId = modelId,
        )
    }

    private fun resolveApiKey(): String? =
        geminiKeyRepository.getApiKey()?.trim()?.ifEmpty { null }

    private suspend fun resolveLiteModelId(): String {
        val prefs = appPreferencesRepository.observePreferences().first()
        return AiModelConfig.modelIdFor(
            tier = AiModelTier.LITE,
            liteOverride = prefs.liteModelIdOverride,
        )
    }

    private suspend fun readPhotoBase64(relativePath: String): String? {
        val bytes = mealPhotoStorage.readBytes(relativePath) ?: return null
        if (bytes.isEmpty()) return null
        return Base64.encode(bytes)
    }
}
