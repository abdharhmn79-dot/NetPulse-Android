package com.netpulse.monitor

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.netpulse.monitor.data.local.SettingsDataStore
import com.netpulse.monitor.data.local.db.NetPulseDatabase
import com.netpulse.monitor.data.monitor.NetworkInfoProvider
import com.netpulse.monitor.data.monitor.NetworkStatsHelper
import com.netpulse.monitor.data.monitor.SpeedTestEngine
import com.netpulse.monitor.data.repository.NetworkRepository
import com.netpulse.monitor.worker.UsageAlertWorker
import java.util.concurrent.TimeUnit

class NetPulseApp : Application() {

    lateinit var repository: NetworkRepository
        private set

    lateinit var speedTestEngine: SpeedTestEngine
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        val database = NetPulseDatabase.getInstance(this)
        val settingsDataStore = SettingsDataStore(this)
        val statsHelper = NetworkStatsHelper(this)
        val networkInfoProvider = NetworkInfoProvider(this)

        repository = NetworkRepository(
            database = database,
            settingsDataStore = settingsDataStore,
            statsHelper = statsHelper,
            networkInfoProvider = networkInfoProvider
        )
        speedTestEngine = SpeedTestEngine()

        createNotificationChannels()
        scheduleUsageAlertWorker()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        val speedChannel = NotificationChannel(
            CHANNEL_SPEED_ID,
            getString(R.string.channel_speed_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.channel_speed_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_ALERT_ID,
            getString(R.string.channel_alert_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = getString(R.string.channel_alert_desc)
            setShowBadge(true)
        }

        manager.createNotificationChannel(speedChannel)
        manager.createNotificationChannel(alertChannel)
    }

    private fun scheduleUsageAlertWorker() {
        val request = PeriodicWorkRequestBuilder<UsageAlertWorker>(30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            USAGE_ALERT_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        const val CHANNEL_SPEED_ID = "netpulse_speed_channel"
        const val CHANNEL_ALERT_ID = "netpulse_alert_channel"
        private const val USAGE_ALERT_WORK_NAME = "netpulse_usage_alert_worker"

        @Volatile
        lateinit var instance: NetPulseApp
            private set
    }
}
