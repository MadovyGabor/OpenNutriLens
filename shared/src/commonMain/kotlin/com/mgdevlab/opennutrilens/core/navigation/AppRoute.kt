package com.mgdevlab.opennutrilens.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object Onboarding : AppRoute

    @Serializable
    data object Dashboard : AppRoute

    @Serializable
    data object Diagnostics : AppRoute

    @Serializable
    data class FoodSearch(
        val dateIso: String,
        val slotName: String,
        val pickerMode: Boolean = false,
    ) : AppRoute

    @Serializable
    data class FoodDetail(
        val dateIso: String,
        val slotName: String,
        val pickerMode: Boolean = false,
    ) : AppRoute

    @Serializable
    data class ManualEntry(
        val dateIso: String,
        val slotName: String,
        val preselectSaveAsTemplate: Boolean = false,
    ) : AppRoute

    @Serializable
    data class Templates(
        val dateIso: String,
        val slotName: String,
    ) : AppRoute

    @Serializable
    data class TemplateComposer(
        val defaultSlotName: String,
    ) : AppRoute

    @Serializable
    data class BarcodeFlow(
        val dateIso: String,
        val slotName: String,
        val editBarcode: String? = null,
    ) : AppRoute

    @Serializable
    data class AiLogger(
        val dateIso: String,
        val slotName: String,
    ) : AppRoute

    @Serializable
    data object AiPreview : AppRoute

    @Serializable
    data class StatsDayDetail(
        val dateIso: String,
    ) : AppRoute

    @Serializable
    data object ProfileSettings : AppRoute

    @Serializable
    data object GoalsSettings : AppRoute

    @Serializable
    data object AiSettings : AppRoute

    @Serializable
    data object DrinkContainersSettings : AppRoute

    @Serializable
    data object WearSettings : AppRoute

    @Serializable
    data object HealthConnectSettings : AppRoute

    @Serializable
    data object BackupSettings : AppRoute
}
