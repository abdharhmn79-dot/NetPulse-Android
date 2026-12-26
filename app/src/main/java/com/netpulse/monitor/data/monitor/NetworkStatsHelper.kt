package com.netpulse.monitor.data.monitor

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import com.netpulse.monitor.domain.model.AppDataUsage
import com.netpulse.monitor.domain.model.DailyUsage
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.domain.model.UsageTotals
import com.netpulse.monitor.util.FormatUtils
import com.netpulse.monitor.util.PermissionUtils
import java.util.Calendar

/**
 * Queries accurate device-wide and per-app network usage using NetworkStatsManager.
 */
class NetworkStatsHelper(private val context: Context) {

    private val networkStatsManager: NetworkStatsManager? =
        context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
    private val packageManager: PackageManager = context.packageManager

    fun getTimeWindow(range: TimeRange, billingCycleDay: Int): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        val start = when (range) {
            TimeRange.TODAY -> startOfDay(cal).timeInMillis
            TimeRange.LAST_7_DAYS -> {
                startOfDay(cal)
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            TimeRange.LAST_30_DAYS -> {
                startOfDay(cal)
                cal.add(Calendar.DAY_OF_YEAR, -29)
                cal.timeInMillis
            }
            TimeRange.BILLING_CYCLE -> {
                val safeDay = billingCycleDay.coerceIn(1, 28)
                val todayDay = cal.get(Calendar.DAY_OF_MONTH)
                startOfDay(cal)
                if (todayDay < safeDay) {
                    cal.add(Calendar.MONTH, -1)
                }
                cal.set(Calendar.DAY_OF_MONTH, safeDay)
                cal.timeInMillis
            }
        }
        return start to now
    }

    fun getRemainingDaysInCycle(billingCycleDay: Int): Int {
        val safeDay = billingCycleDay.coerceIn(1, 28)
        val nowCal = Calendar.getInstance()
        val nextReset = Calendar.getInstance().apply {
            startOfDay(this)
            set(Calendar.DAY_OF_MONTH, safeDay)
            if (timeInMillis <= nowCal.timeInMillis) {
                add(Calendar.MONTH, 1)
            }
        }
        val diffMs = (nextReset.timeInMillis - nowCal.timeInMillis).coerceAtLeast(0L)
        return ((diffMs / MILLIS_PER_DAY) + 1L).toInt().coerceIn(1, 31)
    }

    fun getElapsedDaysInCycle(billingCycleDay: Int): Int {
        val (start, now) = getTimeWindow(TimeRange.BILLING_CYCLE, billingCycleDay)
        val diffMs = (now - start).coerceAtLeast(0L)
        return ((diffMs / MILLIS_PER_DAY) + 1L).toInt().coerceAtLeast(1)
    }

    @Suppress("DEPRECATION")
    fun getUsageTotals(startTimeMs: Long, endTimeMs: Long): UsageTotals {
        val nsm = networkStatsManager ?: return UsageTotals()
        if (!PermissionUtils.hasUsageStatsPermission(context)) return UsageTotals()

        val (wifiRx, wifiTx) = querySummaryForDevice(nsm, ConnectivityManager.TYPE_WIFI, startTimeMs, endTimeMs)
        val (mobRx, mobTx) = querySummaryForDevice(nsm, ConnectivityManager.TYPE_MOBILE, startTimeMs, endTimeMs)

        return UsageTotals(
            wifiRxBytes = wifiRx,
            wifiTxBytes = wifiTx,
            mobileRxBytes = mobRx,
            mobileTxBytes = mobTx
        )
    }

    fun getDailyBreakdown(startTimeMs: Long, endTimeMs: Long): List<DailyUsage> {
        if (!PermissionUtils.hasUsageStatsPermission(context)) return emptyList()
        val results = mutableListOf<DailyUsage>()

        val cal = Calendar.getInstance().apply {
            timeInMillis = startTimeMs
            startOfDay(this)
        }

        while (cal.timeInMillis <= endTimeMs) {
            val dayStart = cal.timeInMillis
            val dayEnd = (dayStart + MILLIS_PER_DAY - 1L).coerceAtMost(endTimeMs)
            val totals = getUsageTotals(dayStart, dayEnd)
            results.add(
                DailyUsage(
                    dayStartMillis = dayStart,
                    label = FormatUtils.formatShortDay(dayStart),
                    wifiBytes = totals.wifiTotalBytes,
                    mobileBytes = totals.mobileTotalBytes
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return results
    }

    @Suppress("DEPRECATION")
    fun getAppDataUsageList(
        startTimeMs: Long,
        endTimeMs: Long,
        includeSystemApps: Boolean
    ): List<AppDataUsage> {
        val nsm = networkStatsManager ?: return emptyList()
        if (!PermissionUtils.hasUsageStatsPermission(context)) return emptyList()

        val usageByUid = mutableMapOf<Int, MutableUidAccum>()

        collectPerUid(nsm, ConnectivityManager.TYPE_WIFI, startTimeMs, endTimeMs, isWifi = true, usageByUid)
        collectPerUid(nsm, ConnectivityManager.TYPE_MOBILE, startTimeMs, endTimeMs, isWifi = false, usageByUid)

        if (usageByUid.isEmpty()) return emptyList()

        val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        } else {
            packageManager.getInstalledApplications(0)
        }

        val appByUid = installedApps.groupBy { it.uid }

        return usageByUid.mapNotNull { (uid, accum) ->
            if (accum.totalBytes <= 0L) return@mapNotNull null

            val matchingApps = appByUid[uid]
            if (matchingApps.isNullOrEmpty()) {
                return@mapNotNull null
            }

            // Pick a primary app representing this UID
            val primaryApp = matchingApps.firstOrNull { app ->
                (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0
            } ?: matchingApps.first()

            val isSystem = (primaryApp.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (primaryApp.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            if (isSystem && !includeSystemApps) return@mapNotNull null

            val label = runCatching {
                packageManager.getApplicationLabel(primaryApp).toString()
            }.getOrDefault(primaryApp.packageName)

            AppDataUsage(
                packageName = primaryApp.packageName,
                appName = label,
                uid = uid,
                isSystemApp = isSystem,
                wifiRxBytes = accum.wifiRx,
                wifiTxBytes = accum.wifiTx,
                mobileRxBytes = accum.mobileRx,
                mobileTxBytes = accum.mobileTx,
                foregroundBytes = accum.foreground,
                backgroundBytes = accum.background
            )
        }.sortedByDescending { it.totalBytes }
    }

    private fun querySummaryForDevice(
        nsm: NetworkStatsManager,
        networkType: Int,
        startTimeMs: Long,
        endTimeMs: Long
    ): Pair<Long, Long> {
        return runCatching {
            val bucket = nsm.querySummaryForDevice(networkType, null, startTimeMs, endTimeMs)
            bucket.rxBytes.coerceAtLeast(0L) to bucket.txBytes.coerceAtLeast(0L)
        }.getOrDefault(0L to 0L)
    }

    private fun collectPerUid(
        nsm: NetworkStatsManager,
        networkType: Int,
        startTimeMs: Long,
        endTimeMs: Long,
        isWifi: Boolean,
        target: MutableMap<Int, MutableUidAccum>
    ) {
        var stats: NetworkStats? = null
        try {
            stats = nsm.querySummary(networkType, null, startTimeMs, endTimeMs)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val uid = bucket.uid
                if (uid < 0) continue

                val rx = bucket.rxBytes.coerceAtLeast(0L)
                val tx = bucket.txBytes.coerceAtLeast(0L)
                if (rx == 0L && tx == 0L) continue

                val entry = target.getOrPut(uid) { MutableUidAccum() }
                if (isWifi) {
                    entry.wifiRx += rx
                    entry.wifiTx += tx
                } else {
                    entry.mobileRx += rx
                    entry.mobileTx += tx
                }
                if (bucket.state == NetworkStats.Bucket.STATE_FOREGROUND) {
                    entry.foreground += (rx + tx)
                } else {
                    entry.background += (rx + tx)
                }
            }
        } catch (_: Exception) {
            // Gracefully ignore restricted UID or vendor stats errors
        } finally {
            runCatching { stats?.close() }
        }
    }

    private fun startOfDay(cal: Calendar): Calendar = cal.apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private data class MutableUidAccum(
        var wifiRx: Long = 0L,
        var wifiTx: Long = 0L,
        var mobileRx: Long = 0L,
        var mobileTx: Long = 0L,
        var foreground: Long = 0L,
        var background: Long = 0L
    ) {
        val totalBytes: Long get() = wifiRx + wifiTx + mobileRx + mobileTx
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
