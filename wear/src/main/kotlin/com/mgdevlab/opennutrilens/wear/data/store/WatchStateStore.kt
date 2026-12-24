package com.mgdevlab.opennutrilens.wear.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mgdevlab.opennutrilens.wear.data.logic.PendingWaterDelta
import com.mgdevlab.opennutrilens.wear.data.logic.PersistedWatchState
import com.mgdevlab.opennutrilens.wear.data.logic.WatchSyncError
import com.mgdevlab.opennutrilens.wear.data.protocol.WearSnapshotPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.watchDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "opennutrilens_watch_state",
)

interface WatchStateStore {
    val stateFlow: Flow<PersistedWatchState>
    suspend fun read(): PersistedWatchState
    suspend fun update(transform: (PersistedWatchState) -> PersistedWatchState): PersistedWatchState
}

class DataStoreWatchStateStore(
    private val context: Context,
    private val json: Json,
) : WatchStateStore {

    private object Keys {
        val SNAPSHOT_JSON = stringPreferencesKey("snapshot_json")
        val PENDING_DELTAS_JSON = stringPreferencesKey("pending_deltas_json")
        val LAST_SYNCED_EPOCH_MS = longPreferencesKey("last_synced_epoch_ms")
        val LAST_SYNC_ERROR = stringPreferencesKey("last_sync_error")
        val LAST_TILE_RENDER_KEY = stringPreferencesKey("last_tile_render_key")
        val SELECTED_CONTAINER_OVERRIDE = stringPreferencesKey("selected_container_override")
    }

    override val stateFlow: Flow<PersistedWatchState> = context.watchDataStore.data.map { prefs ->
        prefs.toPersistedState()
    }

    override suspend fun read(): PersistedWatchState = stateFlow.first()

    override suspend fun update(
        transform: (PersistedWatchState) -> PersistedWatchState,
    ): PersistedWatchState {
        var result = PersistedWatchState()
        context.watchDataStore.edit { prefs ->
            val current = prefs.toPersistedState()
            val updated = transform(current)
            result = updated

            if (updated.snapshot != null) {
                prefs[Keys.SNAPSHOT_JSON] = json.encodeToString(updated.snapshot)
            } else {
                prefs.remove(Keys.SNAPSHOT_JSON)
            }

            if (updated.pendingDeltas.isNotEmpty()) {
                prefs[Keys.PENDING_DELTAS_JSON] = json.encodeToString(updated.pendingDeltas)
            } else {
                prefs.remove(Keys.PENDING_DELTAS_JSON)
            }

            if (updated.lastSyncedEpochMs != null) {
                prefs[Keys.LAST_SYNCED_EPOCH_MS] = updated.lastSyncedEpochMs
            } else {
                prefs.remove(Keys.LAST_SYNCED_EPOCH_MS)
            }

            prefs[Keys.LAST_SYNC_ERROR] = updated.lastError.name

            if (updated.lastTileRenderKey != null) {
                prefs[Keys.LAST_TILE_RENDER_KEY] = updated.lastTileRenderKey
            } else {
                prefs.remove(Keys.LAST_TILE_RENDER_KEY)
            }

            if (updated.selectedContainerOverrideId != null) {
                prefs[Keys.SELECTED_CONTAINER_OVERRIDE] = updated.selectedContainerOverrideId
            } else {
                prefs.remove(Keys.SELECTED_CONTAINER_OVERRIDE)
            }
        }
        return result
    }

    private fun Preferences.toPersistedState(): PersistedWatchState {
        val snapshot = get(Keys.SNAPSHOT_JSON)?.let { raw ->
            try {
                json.decodeFromString<WearSnapshotPayload>(raw)
            } catch (_: Exception) {
                null
            }
        }
        val deltas = get(Keys.PENDING_DELTAS_JSON)?.let { raw ->
            try {
                json.decodeFromString<List<PendingWaterDelta>>(raw)
            } catch (_: Exception) {
                emptyList()
            }
        }.orEmpty()
        val error = get(Keys.LAST_SYNC_ERROR)?.let { raw ->
            WatchSyncError.entries.firstOrNull { it.name == raw }
        } ?: WatchSyncError.NONE

        return PersistedWatchState(
            snapshot = snapshot,
            pendingDeltas = deltas,
            lastSyncedEpochMs = get(Keys.LAST_SYNCED_EPOCH_MS),
            lastError = error,
            lastTileRenderKey = get(Keys.LAST_TILE_RENDER_KEY),
            selectedContainerOverrideId = get(Keys.SELECTED_CONTAINER_OVERRIDE),
        )
    }
}
