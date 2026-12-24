package com.mgdevlab.opennutrilens.wear.tile

import android.content.Context
import androidx.wear.tiles.TileService

interface WatchTileUpdater {
    fun requestWaterTileUpdate()
}

class AndroidWatchTileUpdater(
    private val context: Context,
) : WatchTileUpdater {
    override fun requestWaterTileUpdate() {
        try {
            TileService.getUpdater(context.applicationContext)
                .requestUpdate(WaterTileService::class.java)
        } catch (_: Exception) {
            // Tile updater unavailable on non-Wear hosts or before Tile is added
        }
    }
}
