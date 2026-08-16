package com.screenpulse.core.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.screenpulse.data.preferences.UserPreferencesManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppExclusionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: UserPreferencesManager
) {
    private val packageManager: PackageManager = context.packageManager
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val defaultExclusions = setOf(
        context.packageName, // ScreenPulse
        "com.android.systemui",
        "android",
        "com.google.android.permissioncontroller"
    )

    // Cache excluded packages to avoid runBlocking in every monitoring loop iteration
    private val userExclusions: StateFlow<Set<String>> = preferencesManager.excludedPackages
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    fun isPackageExcluded(packageName: String): Boolean {
        if (packageName.isBlank()) return true
        if (defaultExclusions.contains(packageName)) return true
        
        // Check user exclusions from cached StateFlow
        if (userExclusions.value.contains(packageName)) return true
        
        // Exclude Launchers
        if (isLauncher(packageName)) return true
        
        // Exclude Dialer/Phone
        if (isDialer(packageName)) return true

        return false
    }

    private fun isLauncher(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName == packageName
    }

    private fun isDialer(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DIAL)
        val resolveInfo = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolveInfo?.activityInfo?.packageName == packageName
    }

    fun getAppName(packageName: String): String {
        return try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            packageName
        }
    }
}
