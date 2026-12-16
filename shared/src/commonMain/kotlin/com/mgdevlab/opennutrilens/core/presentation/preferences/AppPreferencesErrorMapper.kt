package com.mgdevlab.opennutrilens.core.presentation.preferences

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.error_preferences_read
import com.mgdevlab.opennutrilens.resources.error_preferences_write

/** Maps domain [AppPreferencesError] values to localized [UiText] messages. */
fun AppPreferencesError.toUiText(): UiText = when (this) {
    AppPreferencesError.READ_FAILED -> UiText.StringRes(Res.string.error_preferences_read)
    AppPreferencesError.WRITE_FAILED -> UiText.StringRes(Res.string.error_preferences_write)
}
