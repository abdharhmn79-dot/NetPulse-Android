package com.netpulse.monitor.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.netpulse.monitor.MainActivity
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.R
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.util.FormatUtils
import com.netpulse.monitor.util.PermissionUtils
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Periodically checks daily and monthly mobile data usage against user-configured limits
 * and posts alert notifications when thresholds are exceeded.
 */
class UsageAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!PermissionUtils.hasUsageStatsPermission(applicationContext)) {
            return Result.success()
        }

        val repo = NetPulseApp.instance.repository
        val settings = repo.settings.first()
        val now = Date()
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(now)
        val dayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)

        // Check monthly billing cycle quota
        val cycleTotals = repo.getUsageTotals(TimeRange.BILLING_CYCLE, settings.billingCycleStartDay)
        val limitBytes = (settings.monthlyMobileLimitGb * 1024f * 1024f * 1024f).toLong().coerceAtLeast(1L)
        val percentUsed = ((cycleTotals.mobileTotalBytes.toDouble() / limitBytes.toDouble()) * 100.0).toInt()

        if (percentUsed >= settings.alertThresholdPercent && settings.lastAlertMonthKey != monthKey) {
            postNotification(
                id = ALERT_MONTHLY_ID,
                title = applicationContext.getString(R.string.alert_quota_title),
                body = applicationContext.getString(
                    R.string.alert_quota_body,
                    percentUsed.coerceAtMost(999),
                    applicationContext.getString(R.string.mobile_data),
                    FormatUtils.formatBytes(cycleTotals.mobileTotalBytes),
                    FormatUtils.formatBytes(limitBytes)
                )
            )
            repo.setLastAlertMonthKey(monthKey)
        }

        // Check daily mobile data alert
        val todayTotals = repo.getUsageTotals(TimeRange.TODAY, settings.billingCycleStartDay)
        val dailyLimitBytes = settings.dailyMobileAlertMb.toLong() * 1024L * 1024L
        if (dailyLimitBytes > 0L &&
            todayTotals.mobileTotalBytes >= dailyLimitBytes &&
            settings.lastDailyAlertDayKey != dayKey
        ) {
            postNotification(
                id = ALERT_DAILY_ID,
                title = applicationContext.getString(R.string.alert_daily_title),
                body = applicationContext.getString(
                    R.string.alert_daily_body,
                    FormatUtils.formatBytes(todayTotals.mobileTotalBytes),
                    FormatUtils.formatBytes(dailyLimitBytes)
                )
            )
            repo.setLastDailyAlertDayKey(dayKey)
        }

        return Result.success()
    }

    private fun postNotification(id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openIntent = PendingIntent.getActivity(
            applicationContext,
            id,
            Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, NetPulseApp.CHANNEL_ALERT_ID)
            .setSmallIcon(R.drawable.ic_notification_speed)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(id, notification)
    }

    companion object {
        private const val ALERT_MONTHLY_ID = 2001
        private const val ALERT_DAILY_ID = 2002
    }
}
