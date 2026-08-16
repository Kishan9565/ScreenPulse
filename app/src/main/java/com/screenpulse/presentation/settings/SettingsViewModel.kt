package com.screenpulse.presentation.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesManager: UserPreferencesManager,
    private val checkPermissionsUseCase: CheckPermissionsUseCase,
    private val exportUsageDataUseCase: ExportUsageDataUseCase,
    private val deleteAllUsageDataUseCase: DeleteAllUsageDataUseCase,
    private val resetEverythingUseCase: ResetEverythingUseCase,
    private val toggleMonitoringUseCase: ToggleMonitoringUseCase,
    private val getMonitoringStateUseCase: GetMonitoringStateUseCase
) : ViewModel() {

    val overlayEnabled: StateFlow<Boolean> = preferencesManager.overlayEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
        
    val dailyGoalMs: StateFlow<Long> = preferencesManager.dailyScreenTimeGoal
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2 * 60 * 60 * 1000L)

    val monitoringState = getMonitoringStateUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.screenpulse.domain.model.MonitoringState.Disabled)

    private val _exportResult = MutableSharedFlow<Result<Unit>>()
    val exportResult = _exportResult.asSharedFlow()

    fun setOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setOverlayEnabled(enabled)
        }
    }
    
    fun setDailyGoal(goalMs: Long) {
        viewModelScope.launch {
            preferencesManager.setDailyScreenTimeGoal(goalMs)
        }
    }

    fun toggleMonitoring(enabled: Boolean) {
        viewModelScope.launch {
            toggleMonitoringUseCase(enabled)
        }
    }

    fun exportData(uri: Uri) {
        viewModelScope.launch {
            val result = exportUsageDataUseCase(uri)
            _exportResult.emit(result)
        }
    }

    fun deleteAllUsageData() {
        viewModelScope.launch {
            deleteAllUsageDataUseCase()
        }
    }

    fun resetEverything() {
        viewModelScope.launch {
            resetEverythingUseCase()
        }
    }

    fun hasUsageAccess(): Boolean = checkPermissionsUseCase.hasUsageAccess()
    fun hasOverlayPermission(): Boolean = checkPermissionsUseCase.hasOverlayPermission()
}
