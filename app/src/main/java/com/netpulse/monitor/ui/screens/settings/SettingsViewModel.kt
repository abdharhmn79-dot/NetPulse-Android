package com.netpulse.monitor.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.data.repository.NetworkRepository
import com.netpulse.monitor.domain.model.AppLanguage
import com.netpulse.monitor.domain.model.AppSettings
import com.netpulse.monitor.domain.model.SpeedUnit
import com.netpulse.monitor.domain.model.ThemeMode
import com.netpulse.monitor.domain.model.TimeRange
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: NetworkRepository = NetPulseApp.instance.repository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    fun setStartOnBoot(enabled: Boolean) = viewModelScope.launch { repository.setStartOnBoot(enabled) }
    fun setRefreshInterval(ms: Long) = viewModelScope.launch { repository.setRefreshInterval(ms) }
    fun setSpeedUnit(unit: SpeedUnit) = viewModelScope.launch { repository.setSpeedUnit(unit) }
    fun setShowStatusBarIcon(show: Boolean) = viewModelScope.launch { repository.setShowStatusBarIcon(show) }
    fun setShowDailyInNotification(show: Boolean) = viewModelScope.launch { repository.setShowDailyInNotification(show) }
    fun setOverlayEnabled(enabled: Boolean) = viewModelScope.launch { repository.setOverlayEnabled(enabled) }
    fun setOverlayOpacity(opacity: Float) = viewModelScope.launch { repository.setOverlayOpacity(opacity) }
    fun setMonthlyLimitGb(limitGb: Float) = viewModelScope.launch { repository.setMonthlyLimitGb(limitGb) }
    fun setDailyAlertMb(limitMb: Int) = viewModelScope.launch { repository.setDailyAlertMb(limitMb) }
    fun setBillingCycleDay(day: Int) = viewModelScope.launch { repository.setBillingCycleDay(day) }
    fun setAlertThreshold(pct: Int) = viewModelScope.launch { repository.setAlertThreshold(pct) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { repository.setLanguage(lang) }
    fun clearHistory() = viewModelScope.launch { repository.clearAllHistory() }

    suspend fun getExportPayload() = Pair(
        repository.getDailyBreakdown(TimeRange.LAST_30_DAYS, settings.value.billingCycleStartDay),
        repository.getAppUsage(TimeRange.LAST_30_DAYS, settings.value.billingCycleStartDay, false)
    )
}
