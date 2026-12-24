package com.mgdevlab.opennutrilens.features.settings.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.DEFAULT_DRINK_CONTAINER_ID
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer

/** Modal editor state for creating or editing a [DrinkContainer]. */
data class DrinkContainerEditorDraft(
    val editingContainer: DrinkContainer? = null,
    val nameInput: String = "",
    val amountInput: String = "",
    val validationError: DrinkContainerMessage? = null,
    val isSaving: Boolean = false,
)

enum class DrinkContainerMessage {
    SAVED,
    DELETED,
    RESET,
    ERROR_INVALID_INPUT,
    ERROR_LAST_CONTAINER,
    ERROR_LIMIT_REACHED,
    ERROR_SAVE_FAILED,
}

data class DrinkContainersSettingsState(
    val containers: List<DrinkContainer> = DrinkContainer.DEFAULT_DRINK_CONTAINERS,
    val selectedContainerId: String = DEFAULT_DRINK_CONTAINER_ID,
    val editorDraft: DrinkContainerEditorDraft? = null,
    val isLoading: Boolean = true,
) {
    val canDelete: Boolean get() = containers.size > 1
}

sealed interface DrinkContainersSettingsIntent {
    data class SelectDefault(val containerId: String) : DrinkContainersSettingsIntent
    data object OpenAddDialog : DrinkContainersSettingsIntent
    data class OpenEditDialog(val container: DrinkContainer) : DrinkContainersSettingsIntent
    data object DismissDialog : DrinkContainersSettingsIntent
    data class UpdateName(val input: String) : DrinkContainersSettingsIntent
    data class UpdateAmount(val input: String) : DrinkContainersSettingsIntent
    data object SaveDraft : DrinkContainersSettingsIntent
    data class DeleteContainer(val containerId: String) : DrinkContainersSettingsIntent
    data object ResetToDefaults : DrinkContainersSettingsIntent
}

sealed interface DrinkContainersSettingsEffect {
    data class ShowMessage(val message: DrinkContainerMessage) : DrinkContainersSettingsEffect
}
