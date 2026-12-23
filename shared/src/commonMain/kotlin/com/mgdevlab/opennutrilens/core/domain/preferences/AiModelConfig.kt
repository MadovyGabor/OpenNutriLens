package com.mgdevlab.opennutrilens.core.domain.preferences

/**
 * Single source of truth mapping user-facing [AiModelTier] choices to concrete Gemini model IDs.
 * Reused across Settings ("Test Key"), AI Logger, and Barcode Label Reader.
 */
object AiModelConfig {
    const val FAST_MODEL_ID = "gemini-2.5-flash"
    const val COMPLEX_MODEL_ID = "gemini-2.5-pro"

    fun modelIdFor(
        tier: AiModelTier,
        fastOverride: String? = null,
        complexOverride: String? = null,
    ): String = when (tier) {
        AiModelTier.FAST -> fastOverride?.trim()?.ifEmpty { null } ?: FAST_MODEL_ID
        AiModelTier.COMPLEX -> complexOverride?.trim()?.ifEmpty { null } ?: COMPLEX_MODEL_ID
    }
}
