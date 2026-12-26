package com.netpulse.monitor.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.netpulse.monitor.NetPulseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings tile allowing instant toggling of the live speed monitor.
 */
class SpeedTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val repo = NetPulseApp.instance.repository
        val currentlyRunning = repo.isServiceRunning.value
        val nextEnabled = !currentlyRunning

        scope.launch {
            repo.setMonitorEnabled(nextEnabled)
        }
        if (nextEnabled) {
            SpeedMonitorService.start(this)
        } else {
            SpeedMonitorService.stop(this)
            FloatingSpeedOverlayService.stop(this)
        }
        updateTileState(overrideActive = nextEnabled)
    }

    private fun updateTileState(overrideActive: Boolean? = null) {
        val tile = qsTile ?: return
        val active = overrideActive ?: NetPulseApp.instance.repository.isServiceRunning.value
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
