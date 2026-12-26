package com.netpulse.monitor.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.data.repository.NetworkRepository
import com.netpulse.monitor.domain.model.AppSettings
import com.netpulse.monitor.domain.model.NetworkDetails
import com.netpulse.monitor.domain.model.SpeedSnapshot
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.domain.model.UsageTotals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DashboardUiState(
    val settings: AppSettings = AppSettings(),
    val isServiceRunning: Boolean = false,
    val liveSpeed: SpeedSnapshot = SpeedSnapshot(),
    val recentSamples: List<SpeedSnapshot> = emptyList(),
    val peakDownloadBytesPerSec: Long = 0L,
    val averageDownloadBytesPerSec: Long = 0L,
    val todayUsage: UsageTotals = UsageTotals(),
    val networkDetails: NetworkDetails = NetworkDetails()
)

class DashboardViewModel(
    private val repository: NetworkRepository = NetPulseApp.instance.repository
) : ViewModel() {

    private val todayUsage = MutableStateFlow(UsageTotals())
    private val networkDetails = MutableStateFlow(NetworkDetails())

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.settings,
        repository.isServiceRunning,
        repository.liveSpeed,
        repository.recentSamples,
        todayUsage,
        networkDetails
    ) { values ->
        val settings = values[0] as AppSettings
        val running = values[1] as Boolean
        val live = values[2] as SpeedSnapshot
        @Suppress("UNCHECKED_CAST")
        val samples = values[3] as List<SpeedSnapshot>
        val usage = values[4] as UsageTotals
        val details = values[5] as NetworkDetails

        val peak = samples.maxOfOrNull { it.downloadBytesPerSec } ?: live.downloadBytesPerSec
        val nonZero = samples.map { it.downloadBytesPerSec }.filter { it > 0L }
        val avg = if (nonZero.isNotEmpty()) nonZero.average().toLong() else 0L

        DashboardUiState(
            settings = settings,
            isServiceRunning = running,
            liveSpeed = live,
            recentSamples = samples,
            peakDownloadBytesPerSec = peak,
            averageDownloadBytesPerSec = avg,
            todayUsage = usage,
            networkDetails = details
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                refreshSnapshot()
                delay(4_000L)
            }
        }
    }

    fun refreshSnapshot() {
        viewModelScope.launch {
            networkDetails.value = runCatching {
                repository.getCurrentNetworkDetails()
            }.getOrDefault(NetworkDetails())

            todayUsage.value = runCatching {
                repository.getUsageTotals(TimeRange.TODAY, uiState.value.settings.billingCycleStartDay)
            }.getOrDefault(todayUsage.value)
        }
    }

    fun setMonitorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMonitorEnabled(enabled)
        }
    }

    fun setOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setOverlayEnabled(enabled)
        }
    }
}
