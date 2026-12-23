package com.mgdevlab.opennutrilens.core.domain.preferences

/**
 * Single source of truth mapping user-facing [AiModelTier] choices to concrete Gemini model IDs.
 * Reused across Settings ("Test Key"), AI Logger, and Barcode Label Reader.
 */
object AiModelConfig {
    const val LITE_MODEL_ID = "gemini-flash-lite-latest"
    const val FAST_MODEL_ID = "gemini-flash-latest"
    const val COMPLEX_MODEL_ID = "gemini-pro-latest"

    fun modelIdFor(
        tier: AiModelTier,
        fastOverride: String? = null,
        complexOverride: String? = null,
        liteOverride: String? = null,
    ): String = when (tier) {
        AiModelTier.LITE -> liteOverride?.trim()?.ifEmpty { null } ?: LITE_MODEL_ID
        AiModelTier.FAST -> fastOverride?.trim()?.ifEmpty { null } ?: FAST_MODEL_ID
        AiModelTier.COMPLEX -> complexOverride?.trim()?.ifEmpty { null } ?: COMPLEX_MODEL_ID
    }
}
