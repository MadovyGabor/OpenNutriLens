package com.mgdevlab.opennutrilens.core.presentation.utils.snackbar

import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/** Deduplication key for active and queued snackbar events. */
data class SnackbarKey(
    val message: UiText,
    val kind: SnackbarKind,
    val actionName: String?,
)

/** Signals processed sequentially by the root [MainScaffoldWrapper] snackbar host. */
sealed interface SnackbarSignal {
    data class Show(val event: SnackbarEvent) : SnackbarSignal
    data object Dismiss : SnackbarSignal
}

/**
 * Application-wide singleton controller for dispatching and dismissing snackbars in strict FIFO
 * order without suspending callers.
 */
class SnackbarController {

    private val _signals = Channel<SnackbarSignal>(Channel.BUFFERED)

    /** Strict FIFO stream of [SnackbarSignal]s consumed by the root scaffold wrapper. */
    val signals: Flow<SnackbarSignal> = _signals.receiveAsFlow()

    /**
     * Compatibility stream of [SnackbarEvent]s for ViewModel unit tests running without UI.
     */
    val events: Flow<SnackbarEvent> = signals.mapNotNull { signal ->
        (signal as? SnackbarSignal.Show)?.event
    }

    private val _liveEvents = MutableStateFlow<Map<SnackbarKey, SnackbarEvent>>(emptyMap())

    /** Currently active or queued snackbars keyed by [SnackbarKey]. */
    val liveEvents: StateFlow<Map<SnackbarKey, SnackbarEvent>> = _liveEvents.asStateFlow()

    /**
     * Enqueues [event] for display if an identical [SnackbarKey] is not already active or queued.
     * Never suspends waiting for UI dismissal.
     */
    fun showSnackbar(event: SnackbarEvent) {
        val key = event.toKey()
        var accepted = false
        _liveEvents.update { current ->
            if (current.containsKey(key)) {
                current
            } else {
                accepted = true
                current + (key to event)
            }
        }
        if (accepted) {
            _signals.trySend(SnackbarSignal.Show(event))
        }
    }

    /** Clears [event] from [liveEvents] once its display finishes or is cancelled. */
    fun onDismissed(event: SnackbarEvent) {
        val key = event.toKey()
        _liveEvents.update { current -> current - key }
    }

    /** Drains pending signals, clears [liveEvents], and dispatches [SnackbarSignal.Dismiss]. */
    fun dismiss() {
        while (_signals.tryReceive().isSuccess) {
            // Drain queued show/dismiss signals before emitting the explicit Dismiss signal.
        }
        _liveEvents.value = emptyMap()
        _signals.trySend(SnackbarSignal.Dismiss)
    }

    private fun SnackbarEvent.toKey(): SnackbarKey = SnackbarKey(
        message = message,
        kind = kind,
        actionName = action?.name,
    )
}
