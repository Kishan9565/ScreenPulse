package com.screenpulse.presentation.usage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.screenpulse.core.util.AppExclusionManager
import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.model.*
import com.screenpulse.domain.repository.UsageRepository
import com.screenpulse.domain.usecase.GetAppLimitStatusesUseCase
import com.screenpulse.domain.usecase.SaveAppLimitUseCase
import com.screenpulse.domain.usecase.DeleteAppLimitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

@HiltViewModel
class AppDetailsViewModel @Inject constructor(
    private val usageRepository: UsageRepository,
    private val getAppLimitStatusesUseCase: GetAppLimitStatusesUseCase,
    private val saveAppLimitUseCase: SaveAppLimitUseCase,
    private val deleteAppLimitUseCase: DeleteAppLimitUseCase,
    private val appExclusionManager: AppExclusionManager,
    private val preferencesManager: UserPreferencesManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val packageName: String = checkNotNull(savedStateHandle["packageName"])

    val appUsageSummary: StateFlow<AppUsageSummary?> = usageRepository.getAllUsage()
        .map { allSessions ->
            val appSessions = allSessions.filter { it.packageName == packageName }
            if (appSessions.isEmpty()) return@map null
            
            AppUsageSummary(
                packageName = packageName,
                appName = appSessions.first().appName,
                totalDurationMs = appSessions.sumOf { it.duration },
                sessionCount = appSessions.size,
                lastUsed = appSessions.maxOf { it.endTime },
                firstUsed = appSessions.minOf { it.startTime },
                longestSessionMs = appSessions.maxOf { it.duration }
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val limitStatus: StateFlow<AppLimitStatus?> = getAppLimitStatusesUseCase()
        .map { statuses -> statuses.find { it.appLimit.packageName == packageName } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isExcluded: StateFlow<Boolean> = preferencesManager.excludedPackages
        .map { it.contains(packageName) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setLimit(durationMs: Long) {
        viewModelScope.launch {
            saveAppLimitUseCase(
                AppLimit(
                    packageName = packageName,
                    limitDurationMs = durationMs,
                    isEnabled = true,
                    warningThresholdMs = (durationMs * 0.8).toLong() // 80% warning
                )
            )
        }
    }

    fun removeLimit() {
        viewModelScope.launch {
            deleteAppLimitUseCase(packageName)
        }
    }

    fun toggleExclusion() {
        viewModelScope.launch {
            if (isExcluded.value) {
                preferencesManager.removeExcludedPackage(packageName)
            } else {
                preferencesManager.addExcludedPackage(packageName)
            }
        }
    }
}
