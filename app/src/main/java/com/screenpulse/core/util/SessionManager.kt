package com.screenpulse.core.util

import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.model.ActiveSession
import com.screenpulse.domain.model.UsageSession
import com.screenpulse.domain.repository.UsageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor(
    private val repository: UsageRepository,
    private val appExclusionManager: AppExclusionManager,
    private val preferencesManager: UserPreferencesManager
) {
    private val _activeSession = MutableStateFlow<ActiveSession?>(null)
    val activeSession: StateFlow<ActiveSession?> = _activeSession.asStateFlow()

    suspend fun startSession(packageName: String) {
        val startTime = System.currentTimeMillis()
        val appName = appExclusionManager.getAppName(packageName)
        _activeSession.value = ActiveSession(
            packageName = packageName,
            appName = appName,
            startTime = startTime,
            durationSeconds = 0
        )
        // Persist for recovery
        preferencesManager.saveActiveSession(packageName, startTime)
    }

    suspend fun finalizeCurrentSession() {
        val session = _activeSession.value ?: return
        saveSessionToDatabase(session)
        _activeSession.value = null
        preferencesManager.saveActiveSession(null, 0L)
    }

    private suspend fun saveSessionToDatabase(session: ActiveSession) {
        val endTime = System.currentTimeMillis()
        
        // Midnight Hardening: Split sessions spanning across days
        val startOfDay = getStartOfDay(session.startTime)
        val endOfDay = startOfDay + (24 * 60 * 60 * 1000L) - 1
        
        if (endTime > endOfDay) {
            // Part 1: From start until midnight
            val duration1 = endOfDay - session.startTime
            if (duration1 > 1000) {
                repository.saveUsageSession(UsageSession(
                    packageName = session.packageName,
                    appName = session.appName,
                    startTime = session.startTime,
                    endTime = endOfDay,
                    duration = duration1,
                    date = startOfDay
                ))
            }
            
            // Part 2: From midnight until end
            val nextDayStart = endOfDay + 1
            val duration2 = endTime - nextDayStart
            if (duration2 > 1000) {
                repository.saveUsageSession(UsageSession(
                    packageName = session.packageName,
                    appName = session.appName,
                    startTime = nextDayStart,
                    endTime = endTime,
                    duration = duration2,
                    date = nextDayStart
                ))
            }
        } else {
            val duration = endTime - session.startTime
            if (duration > 1000) {
                repository.saveUsageSession(UsageSession(
                    packageName = session.packageName,
                    appName = session.appName,
                    startTime = session.startTime,
                    endTime = endTime,
                    duration = duration,
                    date = startOfDay
                ))
            }
        }
    }

    suspend fun recoverStaleSession() {
        val data = preferencesManager.dataStore.data.first()
        val pkg = data[UserPreferencesManager.Keys.ACTIVE_PKG]
        val startTime = data[UserPreferencesManager.Keys.ACTIVE_START_TIME] ?: 0L
        
        if (pkg != null && startTime > 0) {
            // We had a session that didn't close cleanly
            // For recovery, we finalize it at the time it was last "alive" or now (conservative)
            // But if it's too old, we might want to discard it.
            // Let's finalize it as if it ended when the app was closed or now.
            val staleSession = ActiveSession(
                packageName = pkg,
                appName = appExclusionManager.getAppName(pkg),
                startTime = startTime,
                durationSeconds = (System.currentTimeMillis() - startTime) / 1000
            )
            saveSessionToDatabase(staleSession)
            preferencesManager.saveActiveSession(null, 0L)
        }
    }

    fun updateDuration() {
        val session = _activeSession.value ?: return
        val durationSeconds = (System.currentTimeMillis() - session.startTime) / 1000
        _activeSession.value = session.copy(durationSeconds = durationSeconds)
    }

    private fun getStartOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
}