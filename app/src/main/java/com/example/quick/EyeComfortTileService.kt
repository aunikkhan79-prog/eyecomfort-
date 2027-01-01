package com.example.quick

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.example.data.EyeComfortRepository
import com.example.service.OverlayFilterService

class EyeComfortTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val repo = EyeComfortRepository(applicationContext)
        val nextEnabled = !repo.settings.value.masterEnabled
        repo.updateSettings { it.copy(masterEnabled = nextEnabled) }
        if (nextEnabled) {
            OverlayFilterService.sendAction(applicationContext, OverlayFilterService.ACTION_START)
        } else {
            OverlayFilterService.sendAction(applicationContext, OverlayFilterService.ACTION_STOP)
        }
        EyeComfortWidgetProvider.updateAllWidgets(applicationContext, nextEnabled)
        refreshTileState(nextEnabled)
    }

    private fun refreshTileState(overrideEnabled: Boolean? = null) {
        val tile = qsTile ?: return
        val enabled = overrideEnabled ?: EyeComfortRepository(applicationContext).settings.value.masterEnabled
        tile.label = getString(R.string.tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                if (enabled) R.string.tile_subtitle_on else R.string.tile_subtitle_off,
            )
        }
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    companion object {
        fun requestTileUpdate(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, EyeComfortTileService::class.java),
                )
            } catch (_: Exception) {
                // Safe ignore on OEMs where tile is not added yet
            }
        }
    }
}
