package com.mgdevlab.opennutrilens.wear

import android.app.Application
import com.mgdevlab.opennutrilens.wear.data.store.DataStoreWatchStateStore
import com.mgdevlab.opennutrilens.wear.data.store.WatchStateStore
import com.mgdevlab.opennutrilens.wear.data.sync.GmsWatchSyncTransport
import com.mgdevlab.opennutrilens.wear.data.sync.WatchSyncManager
import com.mgdevlab.opennutrilens.wear.data.sync.WatchSyncTransport
import com.mgdevlab.opennutrilens.wear.tile.AndroidWatchTileUpdater
import com.mgdevlab.opennutrilens.wear.tile.WatchTileUpdater
import kotlinx.serialization.json.Json

/**
 * Lightweight Wear OS application hosting a minimal manual service locator (zero Koin/DB bloat).
 */
class WearApplication : Application() {

    val json: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }

    val stateStore: WatchStateStore by lazy {
        DataStoreWatchStateStore(applicationContext, json)
    }

    val tileUpdater: WatchTileUpdater by lazy {
        AndroidWatchTileUpdater(applicationContext)
    }

    val syncTransport: WatchSyncTransport by lazy {
        GmsWatchSyncTransport(applicationContext, json)
    }

    val syncManager: WatchSyncManager by lazy {
        WatchSyncManager(
            store = stateStore,
            transport = syncTransport,
            tileUpdater = tileUpdater,
        )
    }
}
