package com.mgdevlab.opennutrilens.features.ailogger.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult

/** Pure domain contract for analyzing and refining meals via Gemini Structured Output. */
interface GeminiMealAnalyzer {
    suspend fun analyzeMeal(
        apiKey: String,
        request: AiMealAnalysisRequest,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError>

    suspend fun refineMeal(
        apiKey: String,
        request: AiMealRefinementRequest,
    ): OperationResult<AiMealAnalysisResult, AiLoggerError>
}
