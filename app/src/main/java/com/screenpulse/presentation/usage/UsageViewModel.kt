package com.screenpulse.presentation.usage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.screenpulse.domain.model.DailyUsageSummary
import com.screenpulse.domain.model.MonthlyUsageSummary
import com.screenpulse.domain.model.WeeklyUsageSummary
import com.screenpulse.domain.usecase.GetDailyUsageSummaryUseCase
import com.screenpulse.domain.usecase.GetMonthlyUsageSummaryUseCase
import com.screenpulse.domain.usecase.GetWeeklyUsageSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class UsageViewModel @Inject constructor(
    private val getDailyUsageSummaryUseCase: GetDailyUsageSummaryUseCase,
    private val getWeeklyUsageSummaryUseCase: GetWeeklyUsageSummaryUseCase,
    private val getMonthlyUsageSummaryUseCase: GetMonthlyUsageSummaryUseCase
) : ViewModel() {

    val todaySummary: StateFlow<DailyUsageSummary?> = getDailyUsageSummaryUseCase(getStartOfDay())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val weeklySummary: StateFlow<WeeklyUsageSummary?> = getWeeklyUsageSummaryUseCase(getStartOfWeek())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val monthlySummary: StateFlow<MonthlyUsageSummary?> = getMonthlyUsageSummaryUseCase(getStartOfMonth())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

    private fun getStartOfMonth(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
}
