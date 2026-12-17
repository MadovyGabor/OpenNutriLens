package com.mgdevlab.opennutrilens.core.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.error.READ_RETRY_DELAYS_MILLIS
import com.mgdevlab.opennutrilens.core.domain.error.retryReads
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.presentation.locale.applyAppLocaleImmediately
import com.mgdevlab.opennutrilens.core.presentation.preferences.toUiText
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.language_updated
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Root application UI state loaded before dismissing the native splash screen.
 *
 * @property languageTag Active in-app language override (`null` = system default).
 * @property isOnboardingCompleted Whether the user has completed initial goal setup.
 */
data class AppState(
    val languageTag: String? = null,
    val isOnboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/**
 * Root ViewModel managing startup preference observation, splash readiness, retry recovery, and
 * in-app locale updates.
 */
class AppViewModel(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val snackbarController: SnackbarController,
    private val retryDelaysMillis: List<Long> = READ_RETRY_DELAYS_MILLIS,
    private val applyLocaleImmediately: (String) -> Unit = ::applyAppLocaleImmediately,
) : ViewModel() {

    private val _state = MutableStateFlow<AppState?>(null)
    val state: StateFlow<AppState?> = _state.asStateFlow()

    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    private val _startReady = MutableStateFlow(false)
    val startReady: StateFlow<Boolean> = _startReady.asStateFlow()

    private var observeJob: Job? = null

    init {
        startObservingPreferences()
    }

    /** Marks the initial UI frame ready so the Android splash screen can dismiss cleanly. */
    fun onStartReady() {
        _startReady.value = true
    }

    /** Retries loading startup preferences after a terminal read failure. */
    fun retry() {
        _failed.value = false
        startObservingPreferences()
    }

    /** Updates the in-app locale and persists the choice via [AppPreferencesRepository]. */
    fun setLanguage(languageTag: String?) {
        if (languageTag != null) {
            applyLocaleImmediately(languageTag)
        }
        viewModelScope.launch {
            when (val result = appPreferencesRepository.setLanguageTag(languageTag)) {
                is OperationResult.Success -> {
                    snackbarController.showSnackbar(
                        SnackbarEvent(
                            message = UiText.StringRes(Res.string.language_updated),
                            kind = SnackbarKind.SUCCESS,
                        ),
                    )
                }

                is OperationResult.Error -> {
                    snackbarController.showSnackbar(
                        SnackbarEvent(
                            message = result.error.toUiText(),
                            kind = SnackbarKind.ERROR,
                        ),
                    )
                }
            }
        }
    }

    /** Persists the active [themeMode] preference via [AppPreferencesRepository]. */
    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            val result = appPreferencesRepository.setThemeMode(themeMode)
            if (result is OperationResult.Error) {
                snackbarController.showSnackbar(
                    SnackbarEvent(
                        message = result.error.toUiText(),
                        kind = SnackbarKind.ERROR,
                    ),
                )
            }
        }
    }

    private fun startObservingPreferences() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            appPreferencesRepository.observePreferences()
                .retryReads(retryDelaysMillis)
                .catch {
                    _failed.value = true
                }
                .collect { prefs ->
                    _failed.value = false
                    _state.value = AppState(
                        languageTag = prefs.languageTag,
                        isOnboardingCompleted = prefs.isOnboardingCompleted,
                        themeMode = prefs.themeMode,
                    )
                }
        }
    }
}
