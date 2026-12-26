package com.netpulse.monitor.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.util.PermissionUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = NetPulseApp.instance.repository.settings.first()
                if (settings.startOnBoot && settings.monitorEnabled) {
                    SpeedMonitorService.start(context)
                    if (settings.overlayEnabled && PermissionUtils.hasOverlayPermission(context)) {
                        FloatingSpeedOverlayService.start(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
