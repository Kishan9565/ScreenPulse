package com.screenpulse.presentation.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.screenpulse.core.util.FocusManager
import com.screenpulse.data.local.entity.FocusSessionEntity
import com.screenpulse.domain.usecase.GetFocusHistoryUseCase
import com.screenpulse.domain.usecase.GetTotalFocusTimeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val getFocusHistoryUseCase: GetFocusHistoryUseCase,
    private val getTotalFocusTimeUseCase: GetTotalFocusTimeUseCase,
    private val focusManager: FocusManager
) : ViewModel() {

    val focusHistory: StateFlow<List<FocusSessionEntity>> = getFocusHistoryUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalFocusTime: StateFlow<Long> = getTotalFocusTimeUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val isFocusActive: StateFlow<Boolean> = focusManager.isFocusActive
    val remainingSeconds: StateFlow<Long> = focusManager.remainingSeconds

    fun startFocus(durationMinutes: Int) {
        focusManager.startFocus(durationMinutes)
    }

    fun stopFocus() {
        focusManager.stopFocus()
    }
}
