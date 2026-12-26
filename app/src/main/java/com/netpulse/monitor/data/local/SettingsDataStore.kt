package com.netpulse.monitor.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.netpulse.monitor.domain.model.AppLanguage
import com.netpulse.monitor.domain.model.AppSettings
import com.netpulse.monitor.domain.model.SpeedUnit
import com.netpulse.monitor.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.netPulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "netpulse_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val MONITOR_ENABLED = booleanPreferencesKey("monitor_enabled")
        val START_ON_BOOT = booleanPreferencesKey("start_on_boot")
        val REFRESH_INTERVAL_MS = longPreferencesKey("refresh_interval_ms")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val SHOW_STATUS_BAR_ICON = booleanPreferencesKey("show_status_bar_icon")
        val SHOW_DAILY_IN_NOTIF = booleanPreferencesKey("show_daily_in_notif")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val MONTHLY_MOBILE_LIMIT_GB = floatPreferencesKey("monthly_mobile_limit_gb")
        val DAILY_MOBILE_ALERT_MB = intPreferencesKey("daily_mobile_alert_mb")
        val BILLING_CYCLE_DAY = intPreferencesKey("billing_cycle_day")
        val ALERT_THRESHOLD_PERCENT = intPreferencesKey("alert_threshold_percent")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LAST_ALERT_MONTH_KEY = stringPreferencesKey("last_alert_month_key")
        val LAST_DAILY_ALERT_DAY_KEY = stringPreferencesKey("last_daily_alert_day_key")
    }

    val settingsFlow: Flow<AppSettings> = context.netPulseDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            AppSettings(
                monitorEnabled = prefs[Keys.MONITOR_ENABLED] ?: true,
                startOnBoot = prefs[Keys.START_ON_BOOT] ?: true,
                refreshIntervalMs = prefs[Keys.REFRESH_INTERVAL_MS] ?: 1000L,
                speedUnit = runCatching {
                    SpeedUnit.valueOf(prefs[Keys.SPEED_UNIT] ?: SpeedUnit.BYTES.name)
                }.getOrDefault(SpeedUnit.BYTES),
                showStatusBarIcon = prefs[Keys.SHOW_STATUS_BAR_ICON] ?: true,
                showDailyUsageInNotification = prefs[Keys.SHOW_DAILY_IN_NOTIF] ?: true,
                overlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
                overlayOpacity = prefs[Keys.OVERLAY_OPACITY] ?: 0.88f,
                monthlyMobileLimitGb = prefs[Keys.MONTHLY_MOBILE_LIMIT_GB] ?: 20f,
                dailyMobileAlertMb = prefs[Keys.DAILY_MOBILE_ALERT_MB] ?: 1024,
                billingCycleStartDay = (prefs[Keys.BILLING_CYCLE_DAY] ?: 1).coerceIn(1, 28),
                alertThresholdPercent = (prefs[Keys.ALERT_THRESHOLD_PERCENT] ?: 80).coerceIn(50, 100),
                themeMode = runCatching {
                    ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
                }.getOrDefault(ThemeMode.DARK),
                language = runCatching {
                    AppLanguage.valueOf(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.SYSTEM.name)
                }.getOrDefault(AppLanguage.SYSTEM),
                lastAlertMonthKey = prefs[Keys.LAST_ALERT_MONTH_KEY] ?: "",
                lastDailyAlertDayKey = prefs[Keys.LAST_DAILY_ALERT_DAY_KEY] ?: ""
            )
        }

    suspend fun updateMonitorEnabled(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.MONITOR_ENABLED] = enabled }
    }

    suspend fun updateStartOnBoot(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.START_ON_BOOT] = enabled }
    }

    suspend fun updateRefreshInterval(intervalMs: Long) {
        context.netPulseDataStore.edit { it[Keys.REFRESH_INTERVAL_MS] = intervalMs.coerceIn(1000L, 5000L) }
    }

    suspend fun updateSpeedUnit(unit: SpeedUnit) {
        context.netPulseDataStore.edit { it[Keys.SPEED_UNIT] = unit.name }
    }

    suspend fun updateShowStatusBarIcon(show: Boolean) {
        context.netPulseDataStore.edit { it[Keys.SHOW_STATUS_BAR_ICON] = show }
    }

    suspend fun updateShowDailyInNotification(show: Boolean) {
        context.netPulseDataStore.edit { it[Keys.SHOW_DAILY_IN_NOTIF] = show }
    }

    suspend fun updateOverlayEnabled(enabled: Boolean) {
        context.netPulseDataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun updateOverlayOpacity(opacity: Float) {
        context.netPulseDataStore.edit { it[Keys.OVERLAY_OPACITY] = opacity.coerceIn(0.4f, 1.0f) }
    }

    suspend fun updateMonthlyLimitGb(limitGb: Float) {
        context.netPulseDataStore.edit { it[Keys.MONTHLY_MOBILE_LIMIT_GB] = limitGb.coerceIn(0.5f, 1000f) }
    }

    suspend fun updateDailyAlertMb(limitMb: Int) {
        context.netPulseDataStore.edit { it[Keys.DAILY_MOBILE_ALERT_MB] = limitMb.coerceIn(50, 50000) }
    }

    suspend fun updateBillingCycleDay(day: Int) {
        context.netPulseDataStore.edit { it[Keys.BILLING_CYCLE_DAY] = day.coerceIn(1, 28) }
    }

    suspend fun updateAlertThreshold(percent: Int) {
        context.netPulseDataStore.edit { it[Keys.ALERT_THRESHOLD_PERCENT] = percent.coerceIn(50, 100) }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.netPulseDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.netPulseDataStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun updateLastAlertMonthKey(key: String) {
        context.netPulseDataStore.edit { it[Keys.LAST_ALERT_MONTH_KEY] = key }
    }

    suspend fun updateLastDailyAlertDayKey(key: String) {
        context.netPulseDataStore.edit { it[Keys.LAST_DAILY_ALERT_DAY_KEY] = key }
    }
}
