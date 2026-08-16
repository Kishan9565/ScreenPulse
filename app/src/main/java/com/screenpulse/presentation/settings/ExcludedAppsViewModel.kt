package com.screenpulse.presentation.settings

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.screenpulse.data.preferences.UserPreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class AppInfoItem(
    val packageName: String,
    val appName: String,
    val isExcluded: Boolean,
    val isSystemApp: Boolean
)

@HiltViewModel
class ExcludedAppsViewModel @Inject constructor(
    private val preferencesManager: UserPreferencesManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val allApps = flow {
        val pm = context.packageManager
        val installedApps = withContext(Dispatchers.IO) {
            pm.getInstalledApplications(PackageManager.GET_META_DATA)
        }
        emit(installedApps)
    }

    val appsList: StateFlow<List<AppInfoItem>> = combine(
        allApps,
        preferencesManager.excludedPackages,
        searchQuery
    ) { apps, excluded, query ->
        apps.map { app ->
            AppInfoItem(
                packageName = app.packageName,
                appName = context.packageManager.getApplicationLabel(app).toString(),
                isExcluded = excluded.contains(app.packageName),
                isSystemApp = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            )
        }.filter { 
            it.appName.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }.sortedBy { it.appName }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun toggleExclusion(packageName: String) {
        viewModelScope.launch {
            val current = preferencesManager.excludedPackages.first()
            if (current.contains(packageName)) {
                preferencesManager.removeExcludedPackage(packageName)
            } else {
                preferencesManager.addExcludedPackage(packageName)
            }
        }
    }
}
