package com.screenpulse.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.model.ActiveSession
import com.screenpulse.domain.model.DailyUsageSummary
import com.screenpulse.domain.model.MonitoringState
import com.screenpulse.domain.model.StreakStatus
import com.screenpulse.domain.model.UsageInsight
import com.screenpulse.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getMonitoringStateUseCase: GetMonitoringStateUseCase,
    private val getActiveSessionUseCase: GetActiveSessionUseCase,
    private val toggleMonitoringUseCase: ToggleMonitoringUseCase,
    private val checkPermissionsUseCase: CheckPermissionsUseCase,
    private val getDailyUsageSummaryUseCase: GetDailyUsageSummaryUseCase,
    private val getWeeklyUsageSummaryUseCase: GetWeeklyUsageSummaryUseCase,
    private val getStreakUseCase: GetStreakUseCase,
    private val insightGenerator: UsageInsightGenerator,
    private val preferencesManager: UserPreferencesManager
) : ViewModel() {

    val monitoringState: StateFlow<MonitoringState> = getMonitoringStateUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MonitoringState.Disabled)

    val activeSession: StateFlow<ActiveSession?> = getActiveSessionUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todaySummary: StateFlow<DailyUsageSummary?> = getDailyUsageSummaryUseCase(getStartOfDay())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val streakStatus: StateFlow<StreakStatus?> = getStreakUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dailyGoalMs: StateFlow<Long> = preferencesManager.dailyScreenTimeGoal
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 2 * 60 * 60 * 1000L)

    val userName: StateFlow<String> = preferencesManager.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val insights: StateFlow<List<UsageInsight>> = combine(
        todaySummary.filterNotNull(),
        getDailyUsageSummaryUseCase(getStartOfDay() - 24 * 60 * 60 * 1000L),
        getWeeklyUsageSummaryUseCase(getStartOfWeek()),
        streakStatus.filterNotNull(),
        dailyGoalMs
    ) { today, yesterday, weekly, streak, goal ->
        insightGenerator.generateInsights(today, yesterday, weekly, streak, goal)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleMonitoring(enabled: Boolean) {
        viewModelScope.launch {
            toggleMonitoringUseCase(enabled)
        }
    }

    private fun getStartOfDay(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private fun getStartOfWeek(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        }
        return calendar.timeInMillis
    }

    fun hasUsageAccess(): Boolean = checkPermissionsUseCase.hasUsageAccess()
    fun hasOverlayPermission(): Boolean = checkPermissionsUseCase.hasOverlayPermission()
}
