package com.netpulse.monitor

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netpulse.monitor.domain.model.AppSettings
import com.netpulse.monitor.service.FloatingSpeedOverlayService
import com.netpulse.monitor.service.SpeedMonitorService
import com.netpulse.monitor.ui.navigation.NetPulseNavHost
import com.netpulse.monitor.ui.theme.NetPulseTheme
import com.netpulse.monitor.util.LocaleHelper
import com.netpulse.monitor.util.PermissionUtils

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = NetPulseApp.instance.repository

        setContent {
            val settings by repository.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val baseContext = LocalContext.current
            val localizedContext: Context = remember(baseContext, settings.language) {
                LocaleHelper.wrapContext(baseContext, settings.language)
            }
            val layoutDirection = remember(settings.language) {
                LocaleHelper.layoutDirectionFor(settings.language)
            }

            LaunchedEffect(settings.monitorEnabled) {
                if (settings.monitorEnabled && !repository.isServiceRunning.value) {
                    runCatching { SpeedMonitorService.start(this@MainActivity) }
                }
            }

            LaunchedEffect(settings.overlayEnabled) {
                if (settings.overlayEnabled && PermissionUtils.hasOverlayPermission(this@MainActivity)) {
                    runCatching { FloatingSpeedOverlayService.start(this@MainActivity) }
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalLayoutDirection provides layoutDirection
            ) {
                NetPulseTheme(themeMode = settings.themeMode) {
                    NetPulseNavHost()
                }
            }
        }
    }
}
