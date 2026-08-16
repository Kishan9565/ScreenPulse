package com.screenpulse.core.util

import com.screenpulse.domain.usecase.SaveFocusSessionUseCase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FocusManager @Inject constructor(
    private val saveFocusSessionUseCase: SaveFocusSessionUseCase
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var focusJob: Job? = null
    
    private val _isFocusActive = MutableStateFlow(false)
    val isFocusActive: StateFlow<Boolean> = _isFocusActive.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(0L)
    val remainingSeconds: StateFlow<Long> = _remainingSeconds.asStateFlow()

    private var currentFocusDurationMs: Long = 0
    private var focusStartTime: Long = 0
    private var restrictedApps = listOf<String>()

    fun startFocus(durationMinutes: Int, apps: List<String> = emptyList()) {
        val durationMs = durationMinutes * 60 * 1000L
        currentFocusDurationMs = durationMs
        focusStartTime = System.currentTimeMillis()
        restrictedApps = apps
        _remainingSeconds.value = durationMinutes * 60L
        _isFocusActive.value = true

        focusJob?.cancel()
        focusJob = scope.launch {
            while (isActive && _remainingSeconds.value > 0) {
                delay(1000)
                _remainingSeconds.value -= 1
            }
            if (_remainingSeconds.value <= 0) {
                completeFocus()
            }
        }
    }

    private suspend fun completeFocus() {
        saveFocusSessionUseCase(
            startTime = focusStartTime,
            endTime = System.currentTimeMillis(),
            durationMs = currentFocusDurationMs,
            selectedApps = restrictedApps,
            isCompleted = true,
            isInterrupted = false
        )
        _isFocusActive.value = false
        _remainingSeconds.value = 0
    }

    fun stopFocus() {
        focusJob?.cancel()
        scope.launch {
            if (_isFocusActive.value) {
                saveFocusSessionUseCase(
                    startTime = focusStartTime,
                    endTime = System.currentTimeMillis(),
                    durationMs = currentFocusDurationMs - (_remainingSeconds.value * 1000),
                    selectedApps = restrictedApps,
                    isCompleted = false,
                    isInterrupted = true
                )
            }
            _isFocusActive.value = false
            _remainingSeconds.value = 0
        }
    }
    
    fun isAppRestricted(packageName: String): Boolean {
        // For Phase 3 MVP, if focus is active, all tracked apps are restricted 
        // unless a specific list is provided. 
        return _isFocusActive.value && (restrictedApps.isEmpty() || restrictedApps.contains(packageName))
    }
}
