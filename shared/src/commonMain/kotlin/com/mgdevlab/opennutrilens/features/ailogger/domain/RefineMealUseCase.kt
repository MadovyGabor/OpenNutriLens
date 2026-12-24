package com.mgdevlab.opennutrilens.features.ailogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.flow.first

/**
 * Sends a targeted natural-language correction alongside the current [AiMealDraft] and optional
 * meal photo while preserving the draft's active [com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier].
 */
@OptIn(ExperimentalEncodingApi::class)
class RefineMealUseCase(
    private val geminiKeyRepository: GeminiKeyRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val mealPhotoStorage: MealPhotoStorage,
    private val geminiMealAnalyzer: GeminiMealAnalyzer,
) {
    suspend operator fun invoke(
        currentDraft: AiMealDraft,
        refinementInstruction: String,
        photoRelativePath: String?,
        languageTag: String,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError> {
        val cleanedInstruction = refinementInstruction.trim()
        if (cleanedInstruction.isEmpty()) {
            return OperationResult.Error(AiLoggerError.EmptyInput)
        }

        val apiKey = geminiKeyRepository.getApiKey()?.trim()
        if (apiKey.isNullOrEmpty()) {
            return OperationResult.Error(AiLoggerError.MissingApiKey)
        }

        val prefs = runCatching {
            appPreferencesRepository.observePreferences().first()
        }.getOrDefault(AppPreferences())

        val targetTier = currentDraft.usedModelTier
        val modelId = AiModelConfig.modelIdFor(
            tier = targetTier,
            fastOverride = prefs.fastModelIdOverride,
            complexOverride = prefs.complexModelIdOverride,
            liteOverride = prefs.liteModelIdOverride,
        )

        val cleanedPhotoPath = photoRelativePath?.trim()?.ifEmpty { null }
        val photoBase64 = if (cleanedPhotoPath != null) {
            mealPhotoStorage.readBytes(cleanedPhotoPath)?.let { Base64.encode(it) }
        } else {
            null
        }

        val request = AiMealRefinementRequest(
            currentDraft = currentDraft,
            refinementInstruction = cleanedInstruction,
            photoJpegBase64 = photoBase64,
            languageTag = languageTag,
            modelTier = targetTier,
            modelId = modelId,
        )
        return geminiMealAnalyzer.refineMeal(apiKey = apiKey, request = request)
    }
}
