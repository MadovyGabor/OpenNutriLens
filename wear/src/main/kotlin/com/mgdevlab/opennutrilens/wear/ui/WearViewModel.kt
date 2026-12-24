package com.mgdevlab.opennutrilens.wear.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.wear.data.logic.WatchDisplayState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchStateProjector
import com.mgdevlab.opennutrilens.wear.data.store.WatchStateStore
import com.mgdevlab.opennutrilens.wear.data.sync.WatchSyncManager
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

data class WatchUiState(
    val display: WatchDisplayState,
    val showContainerPicker: Boolean = false,
)

class WearViewModel(
    stateStore: WatchStateStore,
    private val syncManager: WatchSyncManager,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {

    private val todayFlow = MutableStateFlow(currentDate())
    private val showPickerFlow = MutableStateFlow(false)

    val state: StateFlow<WatchUiState> = combine(
        stateStore.stateFlow,
        todayFlow,
        syncManager.isSyncing,
        showPickerFlow,
    ) { persisted, today, isSyncing, showPicker ->
        WatchUiState(
            display = WatchStateProjector.projectForDate(
                persisted = persisted,
                today = today,
                isSyncing = isSyncing,
            ),
            showContainerPicker = showPicker,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WatchUiState(
            display = WatchStateProjector.projectForDate(
                persisted = com.mgdevlab.opennutrilens.wear.data.logic.PersistedWatchState(),
                today = currentDate(),
            ),
        ),
    )

    fun onAppResumed() {
        todayFlow.value = currentDate()
        syncManager.onAppOpened()
    }

    fun onAddWater() {
        val amountMl = state.value.display.selectedContainer.amountMl
        viewModelScope.launch {
            syncManager.onWaterTap(deltaMl = amountMl, fromTile = false)
        }
    }

    fun onSubtractWater() {
        val display = state.value.display
        if (display.waterMl <= 0) return
        val delta = -display.selectedContainer.amountMl.coerceAtMost(display.waterMl)
        viewModelScope.launch {
            syncManager.onWaterTap(deltaMl = delta, fromTile = false)
        }
    }

    fun onOpenContainerPicker() {
        showPickerFlow.value = true
    }

    fun onDismissContainerPicker() {
        showPickerFlow.value = false
    }

    fun onSelectContainer(containerId: String) {
        showPickerFlow.value = false
        viewModelScope.launch {
            syncManager.onSelectContainer(containerId)
        }
    }

    fun onManualSync() {
        viewModelScope.launch {
            syncManager.syncNow()
        }
    }

    fun onDismissError() {
        viewModelScope.launch {
            syncManager.dismissError()
        }
    }

    private fun currentDate() = clock.now().toLocalDateTime(timeZoneProvider()).date
}
