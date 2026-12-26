package com.netpulse.monitor.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.netpulse.monitor.MainActivity
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.R
import com.netpulse.monitor.data.monitor.NetworkSpeedTracker
import com.netpulse.monitor.domain.model.AppSettings
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.domain.model.UsageTotals
import com.netpulse.monitor.util.FormatUtils
import com.netpulse.monitor.util.StatusBarIconGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service that samples real-time speed, updates the persistent status bar
 * notification with a dynamic speed icon, and periodically saves history samples.
 */
class SpeedMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val tracker = NetworkSpeedTracker()
    private var monitorJob: Job? = null
    private var settingsJob: Job? = null
    private var currentSettings = AppSettings()

    private var cachedTodayTotals = UsageTotals()
    private var lastTotalsFetchMs = 0L
    private var lastDbRecordMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val repository = NetPulseApp.instance.repository
        repository.setServiceRunning(true)

        settingsJob = serviceScope.launch {
            repository.settings.collectLatest { settings ->
                currentSettings = settings
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            serviceScope.launch {
                NetPulseApp.instance.repository.setMonitorEnabled(false)
            }
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat(buildNotification(0L, 0L))
        startMonitoringLoop()
        return START_STICKY
    }

    private fun startForegroundCompat(notification: Notification) {
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    }

    private fun startMonitoringLoop() {
        if (monitorJob?.isActive == true) return
        val repository = NetPulseApp.instance.repository
        val notificationManager = getSystemService(NotificationManager::class.java)
        tracker.reset()

        monitorJob = serviceScope.launch {
            // Prime first baseline sample
            tracker.sample()
            while (isActive) {
                val intervalMs = currentSettings.refreshIntervalMs.coerceIn(1000L, 5000L)
                delay(intervalMs)

                val snapshot = tracker.sample()
                repository.emitLiveSpeed(snapshot)

                val now = System.currentTimeMillis()
                // Refresh today's usage totals every 30 seconds to keep battery impact minimal
                if (currentSettings.showDailyUsageInNotification &&
                    (now - lastTotalsFetchMs >= 30_000L || lastTotalsFetchMs == 0L)
                ) {
                    lastTotalsFetchMs = now
                    cachedTodayTotals = runCatching {
                        repository.getUsageTotals(TimeRange.TODAY, currentSettings.billingCycleStartDay)
                    }.getOrDefault(cachedTodayTotals)
                }

                // Store speed sample into Room every 15 seconds when traffic is active
                if (now - lastDbRecordMs >= 15_000L && snapshot.totalBytesPerSec > 0L) {
                    lastDbRecordMs = now
                    val netLabel = repository.getCurrentNetworkDetails().connectionType.name
                    runCatching {
                        repository.recordSpeedSample(snapshot, netLabel)
                    }
                }

                val notif = buildNotification(
                    downloadBytesPerSec = snapshot.downloadBytesPerSec,
                    uploadBytesPerSec = snapshot.uploadBytesPerSec
                )
                notificationManager?.notify(NOTIFICATION_ID, notif)
            }
        }
    }

    private fun buildNotification(downloadBytesPerSec: Long, uploadBytesPerSec: Long): Notification {
        val unit = currentSettings.speedUnit
        val dlText = FormatUtils.formatSpeed(downloadBytesPerSec, unit)
        val ulText = FormatUtils.formatSpeed(uploadBytesPerSec, unit)

        val openIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, SpeedMonitorService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, NetPulseApp.CHANNEL_SPEED_ID)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openIntent)
            .setContentTitle(getString(R.string.notif_title_format, dlText, ulText))
            .addAction(0, getString(R.string.notif_action_stop), stopIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (currentSettings.showDailyUsageInNotification) {
            val wifiText = FormatUtils.formatBytes(cachedTodayTotals.wifiTotalBytes)
            val mobileText = FormatUtils.formatBytes(cachedTodayTotals.mobileTotalBytes)
            builder.setContentText(getString(R.string.notif_body_format, wifiText, mobileText))
        }

        if (currentSettings.showStatusBarIcon) {
            val iconCompat = StatusBarIconGenerator.createSpeedIcon(
                this,
                downloadBytesPerSec + uploadBytesPerSec,
                unit
            )
            builder.setSmallIcon(iconCompat)
        } else {
            builder.setSmallIcon(R.drawable.ic_notification_speed)
        }

        return builder.build()
    }

    override fun onDestroy() {
        NetPulseApp.instance.repository.setServiceRunning(false)
        monitorJob?.cancel()
        settingsJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.netpulse.monitor.ACTION_STOP_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, SpeedMonitorService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, SpeedMonitorService::class.java))
        }
    }
}
