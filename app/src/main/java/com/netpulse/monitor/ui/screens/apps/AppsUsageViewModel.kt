package com.netpulse.monitor.ui.screens.apps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.data.repository.NetworkRepository
import com.netpulse.monitor.domain.model.AppDataUsage
import com.netpulse.monitor.domain.model.AppSortOrder
import com.netpulse.monitor.domain.model.TimeRange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class AppsUsageUiState(
    val selectedRange: TimeRange = TimeRange.TODAY,
    val sortOrder: AppSortOrder = AppSortOrder.TOTAL_DESC,
    val includeSystemApps: Boolean = false,
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val allApps: List<AppDataUsage> = emptyList(),
    val filteredApps: List<AppDataUsage> = emptyList(),
    val totalCombinedBytes: Long = 0L
)

class AppsUsageViewModel(
    private val repository: NetworkRepository = NetPulseApp.instance.repository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppsUsageUiState())
    val uiState: StateFlow<AppsUsageUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun selectRange(range: TimeRange) {
        _uiState.value = _uiState.value.copy(selectedRange = range)
        refresh()
    }

    fun selectSort(order: AppSortOrder) {
        _uiState.value = _uiState.value.copy(sortOrder = order)
        applyFilterAndSort()
    }

    fun toggleSystemApps(include: Boolean) {
        _uiState.value = _uiState.value.copy(includeSystemApps = include)
        refresh()
    }

    fun updateSearch(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applyFilterAndSort()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val settings = repository.settings.first()
            val list = runCatching {
                repository.getAppUsage(
                    range = _uiState.value.selectedRange,
                    billingCycleDay = settings.billingCycleStartDay,
                    includeSystemApps = _uiState.value.includeSystemApps
                )
            }.getOrDefault(emptyList())

            _uiState.value = _uiState.value.copy(
                isLoading = false,
                allApps = list,
                totalCombinedBytes = list.sumOf { it.totalBytes }.coerceAtLeast(1L)
            )
            applyFilterAndSort()
        }
    }

    private fun applyFilterAndSort() {
        val current = _uiState.value
        val q = current.searchQuery.trim().lowercase()
        val matched = if (q.isEmpty()) {
            current.allApps
        } else {
            current.allApps.filter {
                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }

        val sorted = when (current.sortOrder) {
            AppSortOrder.TOTAL_DESC -> matched.sortedByDescending { it.totalBytes }
            AppSortOrder.MOBILE_DESC -> matched.sortedByDescending { it.mobileTotalBytes }
            AppSortOrder.WIFI_DESC -> matched.sortedByDescending { it.wifiTotalBytes }
            AppSortOrder.NAME_ASC -> matched.sortedBy { it.appName.lowercase() }
        }

        _uiState.value = current.copy(filteredApps = sorted)
    }
}
