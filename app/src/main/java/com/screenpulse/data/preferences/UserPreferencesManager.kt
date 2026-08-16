package com.screenpulse.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStoreInstance by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val dataStore: DataStore<Preferences> = context.dataStoreInstance

    object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
        val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DAILY_SCREEN_TIME_GOAL = longPreferencesKey("daily_screen_time_goal")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val OVERLAY_SIZE = stringPreferencesKey("overlay_size")
        val BATTERY_PROMPT_SHOWN = booleanPreferencesKey("battery_prompt_shown")
        val OVERLAY_X = floatPreferencesKey("overlay_x")
        val OVERLAY_Y = floatPreferencesKey("overlay_y")
        val EXCLUDED_PACKAGES = stringSetPreferencesKey("excluded_packages")
        val USER_NAME = stringPreferencesKey("user_name")
        
        // Active Session Recovery
        val ACTIVE_PKG = stringPreferencesKey("active_pkg")
        val ACTIVE_START_TIME = longPreferencesKey("active_start_time")
    }

    val onboardingCompleted: Flow<Boolean> = dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }
    val monitoringEnabled: Flow<Boolean> = dataStore.data.map { it[Keys.MONITORING_ENABLED] ?: false }
    val overlayEnabled: Flow<Boolean> = dataStore.data.map { it[Keys.OVERLAY_ENABLED] ?: true }
    val themePreference: Flow<String> = dataStore.data.map { it[Keys.THEME_PREFERENCE] ?: "SYSTEM" }
    val dailyScreenTimeGoal: Flow<Long> = dataStore.data.map { it[Keys.DAILY_SCREEN_TIME_GOAL] ?: (2 * 60 * 60 * 1000L) }
    val excludedPackages: Flow<Set<String>> = dataStore.data.map { it[Keys.EXCLUDED_PACKAGES] ?: emptySet() }
    val userName: Flow<String> = dataStore.data.map { it[Keys.USER_NAME] ?: "" }
    
    val overlayPosition: Flow<Pair<Float, Float>> = dataStore.data.map {
        val x = it[Keys.OVERLAY_X] ?: -1f
        val y = it[Keys.OVERLAY_Y] ?: -1f
        Pair(x, y)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setMonitoringEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.MONITORING_ENABLED] = enabled }
    }

    suspend fun setOverlayEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
    }

    suspend fun setThemePreference(theme: String) {
        dataStore.edit { it[Keys.THEME_PREFERENCE] = theme }
    }

    suspend fun setDailyScreenTimeGoal(goalMs: Long) {
        dataStore.edit { it[Keys.DAILY_SCREEN_TIME_GOAL] = goalMs }
    }

    suspend fun setUserName(name: String) {
        dataStore.edit { it[Keys.USER_NAME] = name }
    }

    suspend fun saveOverlayPosition(x: Float, y: Float) {
        dataStore.edit {
            it[Keys.OVERLAY_X] = x
            it[Keys.OVERLAY_Y] = y
        }
    }

    suspend fun addExcludedPackage(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()
            prefs[Keys.EXCLUDED_PACKAGES] = current + packageName
        }
    }

    suspend fun removeExcludedPackage(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.EXCLUDED_PACKAGES] ?: emptySet()
            prefs[Keys.EXCLUDED_PACKAGES] = current - packageName
        }
    }
    
    suspend fun saveActiveSession(packageName: String?, startTime: Long) {
        dataStore.edit { prefs ->
            if (packageName == null) {
                prefs.remove(Keys.ACTIVE_PKG)
                prefs.remove(Keys.ACTIVE_START_TIME)
            } else {
                prefs[Keys.ACTIVE_PKG] = packageName
                prefs[Keys.ACTIVE_START_TIME] = startTime
            }
        }
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}