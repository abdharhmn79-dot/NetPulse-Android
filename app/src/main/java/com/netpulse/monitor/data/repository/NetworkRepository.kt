package com.netpulse.monitor.data.repository

import com.netpulse.monitor.data.local.SettingsDataStore
import com.netpulse.monitor.data.local.db.NetPulseDatabase
import com.netpulse.monitor.data.local.db.SpeedSampleEntity
import com.netpulse.monitor.data.local.db.SpeedTestResultEntity
import com.netpulse.monitor.data.monitor.NetworkInfoProvider
import com.netpulse.monitor.data.monitor.NetworkStatsHelper
import com.netpulse.monitor.domain.model.AppDataUsage
import com.netpulse.monitor.domain.model.AppLanguage
import com.netpulse.monitor.domain.model.AppSettings
import com.netpulse.monitor.domain.model.DailyUsage
import com.netpulse.monitor.domain.model.NetworkDetails
import com.netpulse.monitor.domain.model.SpeedSnapshot
import com.netpulse.monitor.domain.model.SpeedTestResultItem
import com.netpulse.monitor.domain.model.SpeedUnit
import com.netpulse.monitor.domain.model.ThemeMode
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.domain.model.UsageTotals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Single source of truth connecting live speed stream, Room history, DataStore settings,
 * and Android system network statistics.
 */
class NetworkRepository(
    private val database: NetPulseDatabase,
    private val settingsDataStore: SettingsDataStore,
    private val statsHelper: NetworkStatsHelper,
    private val networkInfoProvider: NetworkInfoProvider
) {
    private val _liveSpeed = MutableStateFlow(SpeedSnapshot())
    val liveSpeed: StateFlow<SpeedSnapshot> = _liveSpeed.asStateFlow()

    private val _recentSamples = MutableStateFlow<List<SpeedSnapshot>>(emptyList())
    val recentSamples: StateFlow<List<SpeedSnapshot>> = _recentSamples.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    val settings: Flow<AppSettings> = settingsDataStore.settingsFlow

    val speedTestHistory: Flow<List<SpeedTestResultItem>> =
        database.speedTestResultDao().observeRecent().map { list ->
            list.map {
                SpeedTestResultItem(
                    id = it.id,
                    timestampMs = it.timestampMs,
                    downloadMbps = it.downloadMbps,
                    uploadMbps = it.uploadMbps,
                    pingMs = it.pingMs,
                    jitterMs = it.jitterMs,
                    networkType = it.networkType
                )
            }
        }

    fun emitLiveSpeed(snapshot: SpeedSnapshot) {
        _liveSpeed.value = snapshot
        val updated = (_recentSamples.value + snapshot).takeLast(60)
        _recentSamples.value = updated
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun getCurrentNetworkDetails(): NetworkDetails = networkInfoProvider.getCurrentNetworkDetails()

    suspend fun recordSpeedSample(snapshot: SpeedSnapshot, networkType: String) = withContext(Dispatchers.IO) {
        database.speedSampleDao().insert(
            SpeedSampleEntity(
                timestampMs = snapshot.timestampMs,
                downloadBytesPerSec = snapshot.downloadBytesPerSec,
                uploadBytesPerSec = snapshot.uploadBytesPerSec,
                networkType = networkType
            )
        )
        // Retain last 7 days of raw speed samples to keep DB lightweight
        val sevenDaysAgo = System.currentTimeMillis() - 7L * 86_400_000L
        database.speedSampleDao().pruneOlderThan(sevenDaysAgo)
    }

    suspend fun saveSpeedTestResult(
        downloadMbps: Float,
        uploadMbps: Float,
        pingMs: Float,
        jitterMs: Float,
        networkType: String
    ) = withContext(Dispatchers.IO) {
        database.speedTestResultDao().insert(
            SpeedTestResultEntity(
                timestampMs = System.currentTimeMillis(),
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                pingMs = pingMs,
                jitterMs = jitterMs,
                networkType = networkType
            )
        )
    }

    suspend fun clearSpeedTestHistory() = withContext(Dispatchers.IO) {
        database.speedTestResultDao().clearAll()
    }

    suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        database.speedSampleDao().clearAll()
        database.speedTestResultDao().clearAll()
        _recentSamples.value = emptyList()
    }

    suspend fun getUsageTotals(range: TimeRange, billingCycleDay: Int): UsageTotals =
        withContext(Dispatchers.IO) {
            val (start, end) = statsHelper.getTimeWindow(range, billingCycleDay)
            statsHelper.getUsageTotals(start, end)
        }

    suspend fun getDailyBreakdown(range: TimeRange, billingCycleDay: Int): List<DailyUsage> =
        withContext(Dispatchers.IO) {
            val (start, end) = statsHelper.getTimeWindow(range, billingCycleDay)
            statsHelper.getDailyBreakdown(start, end)
        }

    suspend fun getAppUsage(
        range: TimeRange,
        billingCycleDay: Int,
        includeSystemApps: Boolean
    ): List<AppDataUsage> = withContext(Dispatchers.IO) {
        val (start, end) = statsHelper.getTimeWindow(range, billingCycleDay)
        statsHelper.getAppDataUsageList(start, end, includeSystemApps)
    }

    fun getRemainingDaysInCycle(billingCycleDay: Int): Int =
        statsHelper.getRemainingDaysInCycle(billingCycleDay)

    fun getElapsedDaysInCycle(billingCycleDay: Int): Int =
        statsHelper.getElapsedDaysInCycle(billingCycleDay)

    // Settings mutations
    suspend fun setMonitorEnabled(enabled: Boolean) = settingsDataStore.updateMonitorEnabled(enabled)
    suspend fun setStartOnBoot(enabled: Boolean) = settingsDataStore.updateStartOnBoot(enabled)
    suspend fun setRefreshInterval(intervalMs: Long) = settingsDataStore.updateRefreshInterval(intervalMs)
    suspend fun setSpeedUnit(unit: SpeedUnit) = settingsDataStore.updateSpeedUnit(unit)
    suspend fun setShowStatusBarIcon(show: Boolean) = settingsDataStore.updateShowStatusBarIcon(show)
    suspend fun setShowDailyInNotification(show: Boolean) = settingsDataStore.updateShowDailyInNotification(show)
    suspend fun setOverlayEnabled(enabled: Boolean) = settingsDataStore.updateOverlayEnabled(enabled)
    suspend fun setOverlayOpacity(opacity: Float) = settingsDataStore.updateOverlayOpacity(opacity)
    suspend fun setMonthlyLimitGb(limitGb: Float) = settingsDataStore.updateMonthlyLimitGb(limitGb)
    suspend fun setDailyAlertMb(limitMb: Int) = settingsDataStore.updateDailyAlertMb(limitMb)
    suspend fun setBillingCycleDay(day: Int) = settingsDataStore.updateBillingCycleDay(day)
    suspend fun setAlertThreshold(percent: Int) = settingsDataStore.updateAlertThreshold(percent)
    suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.updateThemeMode(mode)
    suspend fun setLanguage(language: AppLanguage) = settingsDataStore.updateLanguage(language)
    suspend fun setLastAlertMonthKey(key: String) = settingsDataStore.updateLastAlertMonthKey(key)
    suspend fun setLastDailyAlertDayKey(key: String) = settingsDataStore.updateLastDailyAlertDayKey(key)
}
