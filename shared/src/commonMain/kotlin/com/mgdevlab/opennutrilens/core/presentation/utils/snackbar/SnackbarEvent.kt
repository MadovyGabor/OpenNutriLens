package com.mgdevlab.opennutrilens.core.presentation.utils.snackbar

import com.mgdevlab.opennutrilens.core.presentation.utils.UiText

/**
 * Optional interactive action displayed alongside a snackbar message.
 *
 * @property name Button label shown on the snackbar.
 * @property action Callback invoked when the user taps the action button.
 */
data class SnackbarAction(
    val name: String,
    val action: () -> Unit,
)

/** Semantic category controlling snackbar iconography and theme styling. */
enum class SnackbarKind {
    INFO,
    SUCCESS,
    ERROR,
}

/**
 * UI-ready snackbar payload dispatched through [SnackbarController].
 *
 * @property message Localized message resolved via [UiText].
 * @property action Optional action button.
 * @property kind Visual severity/category of the snackbar.
 */
data class SnackbarEvent(
    val message: UiText,
    val action: SnackbarAction? = null,
    val kind: SnackbarKind = SnackbarKind.INFO,
)
