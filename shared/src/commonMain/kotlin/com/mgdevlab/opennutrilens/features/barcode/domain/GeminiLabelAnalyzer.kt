package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult

/** Domain port for Gemini Lite OCR extraction of product packaging and nutrition tables. */
interface GeminiLabelAnalyzer {
    suspend fun analyzeFrontPhoto(
        apiKey: String,
        photoJpegBase64: String,
        languageTag: String,
        modelId: String,
    ): OperationResult<FrontPhotoExtraction, BarcodeAiError>

    suspend fun analyzeNutritionLabel(
        apiKey: String,
        photoJpegBase64: String,
        languageTag: String,
        modelId: String,
    ): OperationResult<NutritionLabelExtraction, BarcodeAiError>
}
