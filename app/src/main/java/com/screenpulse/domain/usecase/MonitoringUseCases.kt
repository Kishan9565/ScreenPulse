package com.screenpulse.domain.usecase

import android.content.Context
import android.content.Intent
import android.os.Build
import com.screenpulse.core.permissions.PermissionManager
import com.screenpulse.core.util.MonitoringService
import com.screenpulse.core.util.SessionManager
import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.model.ActiveSession
import com.screenpulse.domain.model.MonitoringState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class GetMonitoringStateUseCase @Inject constructor(
    private val preferencesManager: UserPreferencesManager,
    private val permissionManager: PermissionManager
) {
    operator fun invoke(): Flow<MonitoringState> {
        return combine(
            preferencesManager.monitoringEnabled,
            preferencesManager.overlayEnabled,
            MonitoringService.isRunning
        ) { enabled, overlayEnabled, isRunning ->
            when {
                !enabled -> MonitoringState.Disabled
                !permissionManager.hasUsageAccess() -> MonitoringState.PermissionRequired
                overlayEnabled && !permissionManager.hasOverlayPermission() -> MonitoringState.OverlayPermissionRequired
                !isRunning -> MonitoringState.Starting
                else -> MonitoringState.Running
            }
        }
    }
}

class ToggleMonitoringUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: UserPreferencesManager,
    private val permissionManager: PermissionManager
) {
    suspend operator fun invoke(enabled: Boolean) {
        preferencesManager.setMonitoringEnabled(enabled)
        val intent = Intent(context, MonitoringService::class.java)
        if (enabled && permissionManager.hasUsageAccess()) {
            intent.action = MonitoringService.ACTION_START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } else {
            intent.action = MonitoringService.ACTION_STOP
            context.startService(intent)
        }
    }
}

class GetActiveSessionUseCase @Inject constructor(
    private val sessionManager: SessionManager
) {
    operator fun invoke(): Flow<ActiveSession?> = sessionManager.activeSession
}

class CheckPermissionsUseCase @Inject constructor(
    private val permissionManager: PermissionManager
) {
    fun hasUsageAccess() = permissionManager.hasUsageAccess()
    fun hasOverlayPermission() = permissionManager.hasOverlayPermission()
    
    fun getUsageAccessIntent() = permissionManager.getUsageAccessIntent()
    fun getOverlayPermissionIntent() = permissionManager.getOverlayPermissionIntent()
}
