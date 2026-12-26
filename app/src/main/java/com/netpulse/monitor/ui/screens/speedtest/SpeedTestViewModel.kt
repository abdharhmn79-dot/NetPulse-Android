package com.netpulse.monitor.ui.screens.speedtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.netpulse.monitor.NetPulseApp
import com.netpulse.monitor.data.monitor.SpeedTestEngine
import com.netpulse.monitor.data.repository.NetworkRepository
import com.netpulse.monitor.domain.model.SpeedTestPhase
import com.netpulse.monitor.domain.model.SpeedTestResultItem
import com.netpulse.monitor.domain.model.SpeedTestState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SpeedTestViewModel(
    private val repository: NetworkRepository = NetPulseApp.instance.repository,
    private val engine: SpeedTestEngine = NetPulseApp.instance.speedTestEngine
) : ViewModel() {

    private val _state = MutableStateFlow(SpeedTestState())
    val state: StateFlow<SpeedTestState> = _state.asStateFlow()

    val history: StateFlow<List<SpeedTestResultItem>> = repository.speedTestHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private var testJob: Job? = null

    fun startTest() {
        if (testJob?.isActive == true) return
        val details = repository.getCurrentNetworkDetails()
        val label = details.networkLabel.ifBlank { details.connectionType.name }

        testJob = viewModelScope.launch {
            engine.runTest(label).collect { newState ->
                _state.value = newState
                if (newState.phase == SpeedTestPhase.DONE) {
                    repository.saveSpeedTestResult(
                        downloadMbps = newState.downloadMbps,
                        uploadMbps = newState.uploadMbps,
                        pingMs = newState.pingMs,
                        jitterMs = newState.jitterMs,
                        networkType = label
                    )
                }
            }
        }
    }

    fun cancelTest() {
        testJob?.cancel()
        testJob = null
        _state.value = SpeedTestState(phase = SpeedTestPhase.IDLE)
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearSpeedTestHistory()
        }
    }
}
