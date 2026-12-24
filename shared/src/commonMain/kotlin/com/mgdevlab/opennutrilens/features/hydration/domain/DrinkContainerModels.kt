package com.mgdevlab.opennutrilens.features.hydration.domain

/**
 * Built-in localized drink container presets seeded on first launch and during migration.
 */
enum class DefaultDrinkContainerPreset(
    val id: String,
    val defaultAmountMl: Int,
    val defaultSortOrder: Int,
) {
    SIP(id = "preset_sip", defaultAmountMl = 50, defaultSortOrder = 0),
    GLASS(id = "preset_glass", defaultAmountMl = 250, defaultSortOrder = 1),
    BOTTLE(id = "preset_bottle", defaultAmountMl = 500, defaultSortOrder = 2),
    LARGE_BOTTLE(id = "preset_large_bottle", defaultAmountMl = 1000, defaultSortOrder = 3),
    ;

    companion object {
        fun fromKey(key: String?): DefaultDrinkContainerPreset? =
            key?.let { raw -> entries.firstOrNull { it.name == raw } }
    }
}

/**
 * Shared drink container preset used by both the phone HydrationCard and Wear OS companion app.
 *
 * When [name] is blank and [presetKey] is non-null, UI resolves the localized default label for
 * [presetKey] (EN / HU / SK).
 */
data class DrinkContainer(
    val id: String,
    val name: String,
    val amountMl: Int,
    val sortOrder: Int,
    val presetKey: DefaultDrinkContainerPreset? = null,
    val updatedAtEpochMs: Long = 0L,
) {
    val usesLocalizedDefaultName: Boolean
        get() = name.isBlank() && presetKey != null

    companion object {
        const val MIN_CONTAINER_ML: Int = 10
        const val MAX_CONTAINER_ML: Int = 5000
        const val MAX_CONTAINER_NAME_LENGTH: Int = 32
        const val MAX_CONTAINERS_COUNT: Int = 12

        val DEFAULT_DRINK_CONTAINERS: List<DrinkContainer> = DefaultDrinkContainerPreset.entries.map { preset ->
            DrinkContainer(
                id = preset.id,
                name = "",
                amountMl = preset.defaultAmountMl,
                sortOrder = preset.defaultSortOrder,
                presetKey = preset,
                updatedAtEpochMs = 0L,
            )
        }

        /**
         * Returns the active container matching [selectedId], or the first available container (or
         * default Glass fallback if [containers] is empty).
         */
        fun resolveSelected(
            containers: List<DrinkContainer>,
            selectedId: String,
        ): DrinkContainer {
            if (containers.isEmpty()) return DEFAULT_DRINK_CONTAINERS[1]
            return containers.firstOrNull { it.id == selectedId } ?: containers.first()
        }

        /**
         * Pure Kotlin localized preset fallback label used when building background Wear snapshots
         * outside a Compose context.
         */
        fun resolveFallbackLabel(
            preset: DefaultDrinkContainerPreset,
            languageTag: String?,
        ): String {
            val lang = languageTag?.lowercase()?.substringBefore('-')?.substringBefore('_') ?: "en"
            return when (lang) {
                "hu" -> when (preset) {
                    DefaultDrinkContainerPreset.SIP -> "Korty"
                    DefaultDrinkContainerPreset.GLASS -> "Pohár"
                    DefaultDrinkContainerPreset.BOTTLE -> "Palack"
                    DefaultDrinkContainerPreset.LARGE_BOTTLE -> "Kulacs"
                }
                "sk" -> when (preset) {
                    DefaultDrinkContainerPreset.SIP -> "Dúšok"
                    DefaultDrinkContainerPreset.GLASS -> "Pohár"
                    DefaultDrinkContainerPreset.BOTTLE -> "Fľaša"
                    DefaultDrinkContainerPreset.LARGE_BOTTLE -> "Veľká fľaša"
                }
                else -> when (preset) {
                    DefaultDrinkContainerPreset.SIP -> "Sip"
                    DefaultDrinkContainerPreset.GLASS -> "Glass"
                    DefaultDrinkContainerPreset.BOTTLE -> "Bottle"
                    DefaultDrinkContainerPreset.LARGE_BOTTLE -> "Large Bottle"
                }
            }
        }
    }
}
