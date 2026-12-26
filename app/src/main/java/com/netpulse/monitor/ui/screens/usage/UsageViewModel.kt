package com.netpulse.monitor.ui.screens.usage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.data.repository.NetworkRepository
import com.netpulse.monitor.domain.model.AppSettings
import com.netpulse.monitor.domain.model.DailyUsage
import com.netpulse.monitor.domain.model.NetworkFilter
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.domain.model.UsageTotals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class UsageUiState(
    val selectedRange: TimeRange = TimeRange.LAST_7_DAYS,
    val selectedFilter: NetworkFilter = NetworkFilter.ALL,
    val isLoading: Boolean = false,
    val totals: UsageTotals = UsageTotals(),
    val cycleTotals: UsageTotals = UsageTotals(),
    val dailyBreakdown: List<DailyUsage> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val daysRemainingInCycle: Int = 1,
    val projectedMonthlyMobileBytes: Long = 0L
)

class UsageViewModel(
    private val repository: NetworkRepository = NetPulseApp.instance.repository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UsageUiState())
    val uiState: StateFlow<UsageUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun selectRange(range: TimeRange) {
        _uiState.value = _uiState.value.copy(selectedRange = range)
        refresh()
    }

    fun selectFilter(filter: NetworkFilter) {
        _uiState.value = _uiState.value.copy(selectedFilter = filter)
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val settings = repository.settings.first()
            val range = _uiState.value.selectedRange
            val totals = runCatching {
                repository.getUsageTotals(range, settings.billingCycleStartDay)
            }.getOrDefault(UsageTotals())
            val cycleTotals = runCatching {
                repository.getUsageTotals(TimeRange.BILLING_CYCLE, settings.billingCycleStartDay)
            }.getOrDefault(UsageTotals())
            val daily = runCatching {
                repository.getDailyBreakdown(range, settings.billingCycleStartDay)
            }.getOrDefault(emptyList())

            val elapsed = repository.getElapsedDaysInCycle(settings.billingCycleStartDay)
            val remaining = repository.getRemainingDaysInCycle(settings.billingCycleStartDay)
            val projected = ((cycleTotals.mobileTotalBytes.toDouble() / elapsed.toDouble()) * 30.0).toLong()

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                settings = settings,
                totals = totals,
                cycleTotals = cycleTotals,
                dailyBreakdown = daily,
                daysRemainingInCycle = remaining,
                projectedMonthlyMobileBytes = projected
            )
        }
    }

    suspend fun getAppsForExport() = repository.getAppUsage(
        range = _uiState.value.selectedRange,
        billingCycleDay = _uiState.value.settings.billingCycleStartDay,
        includeSystemApps = false
    )
}
