package com.focusguard.app.service

import com.focusguard.app.domain.MonitoringStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process reactive state bus connecting MonitoringService to Compose UI (<1s refresh, FR-12).
 */
data class LiveMonitorSnapshot(
    val status: MonitoringStatus = MonitoringStatus.OFF,
    val sessionSeconds: Int = 0,
    val breakRemainingMillis: Long = 0L,
    val activeForegroundPackage: String? = null,
    val isServiceRunning: Boolean = false
)

sealed class MonitorUiEvent {
    data object OpenLimitAlert : MonitorUiEvent()
    data object OpenBreakFinished : MonitorUiEvent()
    data object OpenPermissions : MonitorUiEvent()
}

object LiveMonitorBus {
    private val _state = MutableStateFlow(LiveMonitorSnapshot())
    val state: StateFlow<LiveMonitorSnapshot> = _state.asStateFlow()

    private val _events = MutableSharedFlow<MonitorUiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<MonitorUiEvent> = _events.asSharedFlow()

    fun update(snapshot: LiveMonitorSnapshot) {
        _state.value = snapshot
    }

    fun emitEvent(event: MonitorUiEvent) {
        _events.tryEmit(event)
    }
}
