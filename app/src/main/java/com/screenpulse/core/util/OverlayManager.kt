package com.screenpulse.core.util

import android.content.Context
import com.screenpulse.core.designsystem.components.OverlayView
import com.screenpulse.core.permissions.PermissionManager
import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.model.ActiveSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OverlayManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: UserPreferencesManager,
    private val permissionManager: PermissionManager
) {
    private var overlayView: OverlayView? = null

    suspend fun updateOverlay(activeSession: ActiveSession?) {
        val isOverlayEnabled = preferencesManager.overlayEnabled.first()
        
        if (activeSession == null || !isOverlayEnabled || !permissionManager.hasOverlayPermission()) {
            hideOverlay()
            return
        }

        if (overlayView == null) {
            overlayView = OverlayView(context, preferencesManager)
            val pos = preferencesManager.overlayPosition.first()
            overlayView?.show(
                activeSession.appName,
                formatDuration(activeSession.durationSeconds),
                pos.first,
                pos.second
            )
        } else {
            overlayView?.updateData(
                activeSession.appName,
                formatDuration(activeSession.durationSeconds)
            )
        }
    }

    fun hideOverlay() {
        overlayView?.hide()
        overlayView = null
    }

    private fun formatDuration(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return "%02d:%02d".format(mins, secs)
    }
}
