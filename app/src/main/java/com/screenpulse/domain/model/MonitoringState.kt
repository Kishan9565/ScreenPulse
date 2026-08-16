package com.screenpulse.domain.model

sealed class MonitoringState {
    object Disabled : MonitoringState()
    object Starting : MonitoringState()
    object Running : MonitoringState()
    object PermissionRequired : MonitoringState()
    object OverlayPermissionRequired : MonitoringState()
    object Error : MonitoringState()
    object Stopped : MonitoringState()
}

data class ActiveSession(
    val packageName: String,
    val appName: String,
    val startTime: Long,
    val durationSeconds: Long
)
