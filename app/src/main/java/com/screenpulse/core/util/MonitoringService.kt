package com.screenpulse.core.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.screenpulse.MainActivity
import com.screenpulse.R
import com.screenpulse.core.permissions.PermissionManager
import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.usecase.GetAppLimitStatusesUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject

@AndroidEntryPoint
class MonitoringService : Service() {

    @Inject
    lateinit var foregroundAppDetector: ForegroundAppDetector

    @Inject
    lateinit var appExclusionManager: AppExclusionManager

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var overlayManager: OverlayManager

    @Inject
    lateinit var blockerManager: BlockerManager

    @Inject
    lateinit var focusManager: FocusManager

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    @Inject
    lateinit var permissionManager: PermissionManager

    @Inject
    lateinit var preferencesManager: UserPreferencesManager
    
    @Inject
    lateinit var getAppLimitStatusesUseCase: GetAppLimitStatusesUseCase

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var monitoringJob: Job? = null

    private val warnedPackages = mutableSetOf<String>()

    private var unknownStateCount = 0
    private val MAX_UNKNOWN_STATE_TOLERANCE = 4 // Increased tolerance to ~4 seconds for stability

    companion object {
        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning

        const val ACTION_START = "START_MONITORING"
        const val ACTION_STOP = "STOP_MONITORING"
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startMonitoring()
            ACTION_STOP -> stopMonitoring()
        }
        return START_STICKY
    }

    private fun startMonitoring() {
        if (_isRunning.value) return
        
        if (!permissionManager.hasUsageAccess()) {
            stopSelf()
            return
        }

        _isRunning.value = true
        startForeground(Constants.MONITORING_NOTIFICATION_ID, createNotification())

        monitoringJob = serviceScope.launch {
            // Active Session Recovery: Finalize any session that was interrupted by a crash/restart
            sessionManager.recoverStaleSession()
            
            var currentPackage: String? = null
            var currentDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

            while (isActive) {
                // Runtime permission re-check
                if (!permissionManager.hasUsageAccess()) {
                    withContext(NonCancellable) {
                        stopMonitoring()
                    }
                    break
                }

                // Midnight Check: Reset sessions and warnings at midnight
                val nowDay = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
                if (nowDay != currentDay) {
                    sessionManager.finalizeCurrentSession()
                    currentPackage = null
                    currentDay = nowDay
                    warnedPackages.clear()
                    widgetUpdater.update()
                }

                val foregroundPackage = foregroundAppDetector.getForegroundPackage()

                if (foregroundPackage != null && !appExclusionManager.isPackageExcluded(foregroundPackage)) {
                    unknownStateCount = 0
                    if (foregroundPackage != currentPackage) {
                        sessionManager.finalizeCurrentSession()
                        sessionManager.startSession(foregroundPackage)
                        currentPackage = foregroundPackage
                        blockerManager.resetIgnoredPackage(foregroundPackage)
                        widgetUpdater.update()
                    } else {
                        sessionManager.updateDuration()
                    }
                    
                    checkAppLimitsAndFocus(foregroundPackage)
                    
                } else {
                    // Handle transient unknown/system states (launcher, notification shade, etc.)
                    unknownStateCount++
                    if (unknownStateCount >= MAX_UNKNOWN_STATE_TOLERANCE) {
                        if (currentPackage != null) {
                            sessionManager.finalizeCurrentSession()
                            currentPackage = null
                            blockerManager.hideBlocker()
                            widgetUpdater.update()
                        }
                    }
                    // Keep the current session alive temporarily during gaps
                }

                overlayManager.updateOverlay(sessionManager.activeSession.value)
                
                delay(Constants.MONITORING_INTERVAL_MS)
            }
        }
    }

    private suspend fun checkAppLimitsAndFocus(packageName: String) {
        // 1. Focus Mode priority
        if (focusManager.isFocusActive.value && focusManager.isAppRestricted(packageName)) {
            val remaining = focusManager.remainingSeconds.value
            blockerManager.showBlocker(
                title = "Focus Mode Active",
                message = "You planned to stay away from your apps. ${formatTimer(remaining)} remaining.",
                packageName = packageName,
                onContinue = {}
            )
            return
        }

        // 2. App Limits
        val statuses = getAppLimitStatusesUseCase().first()
        val appStatus = statuses.find { it.appLimit.packageName == packageName }
        
        if (appStatus != null && appStatus.appLimit.isEnabled) {
            if (appStatus.isLimitReached) {
                blockerManager.showBlocker(
                    title = "Limit Reached",
                    message = "You've used ${appStatus.appLimit.packageName} for ${formatDuration(appStatus.appLimit.limitDurationMs)} today.",
                    packageName = packageName,
                    onContinue = {}
                )
            } else if (appStatus.isWarningReached && !warnedPackages.contains(packageName)) {
                sendWarningNotification(packageName, appStatus.appLimit.limitDurationMs - appStatus.usedDurationMs)
                warnedPackages.add(packageName)
            }
        } else {
            // Hide blocker if limit was removed or focus ended
            blockerManager.hideBlocker()
        }
    }

    private fun sendWarningNotification(packageName: String, remainingMs: Long) {
        if (!permissionManager.getNotificationPermissionStatus()) return

        val appName = appExclusionManager.getAppName(packageName)
        val notification = NotificationCompat.Builder(this, Constants.MONITORING_CHANNEL_ID)
            .setContentTitle("Limit Warning")
            .setContentText("$appName: ${formatDuration(remainingMs)} remaining.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(this).notify(packageName.hashCode(), notification)
        } catch (e: SecurityException) {
            // Ignore
        }
    }

    private fun formatDuration(ms: Long): String {
        val mins = ms / (1000 * 60)
        val hrs = mins / 60
        return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
    }

    private fun formatTimer(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return "%02d:%02d".format(mins, secs)
    }

    private fun stopMonitoring() {
        monitoringJob?.cancel()
        serviceScope.launch(NonCancellable) {
            sessionManager.finalizeCurrentSession()
            overlayManager.hideOverlay()
            blockerManager.hideBlocker()
            _isRunning.value = false
            widgetUpdater.update()
            stopForeground(true)
            stopSelf()
        }
    }

    private fun createNotification() = NotificationCompat.Builder(this, Constants.MONITORING_CHANNEL_ID)
        .setContentTitle("ScreenPulse is active")
        .setContentText("Monitoring screen time to help you stay focused.")
        .setSmallIcon(R.mipmap.ic_launcher)
        .setOngoing(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setSilent(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                Constants.MONITORING_CHANNEL_ID,
                "Monitoring Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows that ScreenPulse is tracking your usage."
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }
}
