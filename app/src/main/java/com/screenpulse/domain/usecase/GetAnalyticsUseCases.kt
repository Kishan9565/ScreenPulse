package com.screenpulse.domain.usecase

import com.screenpulse.domain.model.*
import com.screenpulse.domain.repository.UsageRepository
import com.screenpulse.core.util.SessionManager
import com.screenpulse.core.util.AppCategoryManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.*
import javax.inject.Inject

class GetDailyUsageSummaryUseCase @Inject constructor(
    private val repository: UsageRepository,
    private val sessionManager: SessionManager,
    private val categoryManager: AppCategoryManager
) {
    operator fun invoke(date: Long): Flow<DailyUsageSummary> {
        return combine(
            repository.getDailyUsage(date),
            sessionManager.activeSession
        ) { persistedSessions, activeSession ->
            val allSessions = persistedSessions.toMutableList()
            
            // Integrate active session if it belongs to the same day
            activeSession?.let { active ->
                val startOfDay = getStartOfDay(active.startTime)
                if (startOfDay == date) {
                    allSessions.add(UsageSession(
                        packageName = active.packageName,
                        appName = active.appName,
                        startTime = active.startTime,
                        endTime = System.currentTimeMillis(),
                        duration = active.durationSeconds * 1000,
                        date = startOfDay
                    ))
                }
            }

            val appSummaries = allSessions.groupBy { it.packageName }
                .map { (packageName, sessions) ->
                    AppUsageSummary(
                        packageName = packageName,
                        appName = sessions.first().appName,
                        totalDurationMs = sessions.sumOf { it.duration },
                        sessionCount = sessions.size,
                        lastUsed = sessions.maxOf { it.endTime },
                        firstUsed = sessions.minOf { it.startTime },
                        longestSessionMs = sessions.maxOf { it.duration },
                        category = categoryManager.getCategory(packageName).displayName
                    )
                }
                .sortedByDescending { it.totalDurationMs }

            val totalDuration = appSummaries.sumOf { it.totalDurationMs }
            val sessionCount = allSessions.size
            val avgDuration = if (sessionCount > 0) totalDuration / sessionCount else 0L
            val longestSession = allSessions.maxOfOrNull { it.duration } ?: 0L
            
            val categorySummaries = appSummaries.groupBy { it.category }
                .mapValues { it.value.sumOf { app -> app.totalDurationMs } }

            DailyUsageSummary(
                date = date,
                totalDurationMs = totalDuration,
                appSummaries = appSummaries,
                categorySummaries = categorySummaries,
                mostUsedApp = appSummaries.firstOrNull(),
                sessionCount = sessionCount,
                averageSessionDurationMs = avgDuration,
                longestSessionDurationMs = longestSession
            )
        }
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

class GetWeeklyUsageSummaryUseCase @Inject constructor(
    private val repository: UsageRepository,
    private val categoryManager: AppCategoryManager
) {
    operator fun invoke(startOfWeek: Long): Flow<WeeklyUsageSummary> {
        return repository.getAllUsage().map { allSessions ->
            val endOfWeek = startOfWeek + (7 * 24 * 60 * 60 * 1000L)
            val weekSessions = allSessions.filter { it.date in startOfWeek until endOfWeek }
            
            val totalDuration = weekSessions.sumOf { it.duration }
            val dayWiseUsage = weekSessions.groupBy { 
                val cal = Calendar.getInstance()
                cal.timeInMillis = it.date
                cal.get(Calendar.DAY_OF_WEEK)
            }.mapValues { it.value.sumOf { session -> session.duration } }

            val appSummaries = weekSessions.groupBy { it.packageName }
                .map { (packageName, sessions) ->
                    AppUsageSummary(
                        packageName = packageName,
                        appName = sessions.first().appName,
                        totalDurationMs = sessions.sumOf { it.duration },
                        sessionCount = sessions.size,
                        lastUsed = sessions.maxOf { it.endTime },
                        firstUsed = sessions.minOf { it.startTime },
                        longestSessionMs = sessions.maxOf { it.duration },
                        category = categoryManager.getCategory(packageName).displayName
                    )
                }.sortedByDescending { it.totalDurationMs }
                
            val categorySummaries = appSummaries.groupBy { it.category }
                .mapValues { it.value.sumOf { app -> app.totalDurationMs } }

            WeeklyUsageSummary(
                startDate = startOfWeek,
                endDate = endOfWeek,
                totalDurationMs = totalDuration,
                dailyAverageMs = totalDuration / 7,
                mostUsedApp = appSummaries.firstOrNull(),
                dayWiseUsage = dayWiseUsage,
                categorySummaries = categorySummaries
            )
        }
    }
}

class GetMonthlyUsageSummaryUseCase @Inject constructor(
    private val repository: UsageRepository,
    private val categoryManager: AppCategoryManager
) {
    operator fun invoke(startOfMonth: Long): Flow<MonthlyUsageSummary> {
        return repository.getAllUsage().map { allSessions ->
            val calendar = Calendar.getInstance().apply { timeInMillis = startOfMonth }
            calendar.add(Calendar.MONTH, 1)
            val endOfMonth = calendar.timeInMillis
            
            val monthSessions = allSessions.filter { it.date in startOfMonth until endOfMonth }
            
            val totalDuration = monthSessions.sumOf { it.duration }
            
            val appSummaries = monthSessions.groupBy { it.packageName }
                .map { (packageName, sessions) ->
                    AppUsageSummary(
                        packageName = packageName,
                        appName = sessions.first().appName,
                        totalDurationMs = sessions.sumOf { it.duration },
                        sessionCount = sessions.size,
                        lastUsed = sessions.maxOf { it.endTime },
                        firstUsed = sessions.minOf { it.startTime },
                        longestSessionMs = sessions.maxOf { it.duration },
                        category = categoryManager.getCategory(packageName).displayName
                    )
                }.sortedByDescending { it.totalDurationMs }
                
            val categorySummaries = appSummaries.groupBy { it.category }
                .mapValues { it.value.sumOf { app -> app.totalDurationMs } }

            val daysInMonth = ( (endOfMonth - startOfMonth) / (24 * 60 * 60 * 1000L) ).toInt()

            MonthlyUsageSummary(
                startDate = startOfMonth,
                endDate = endOfMonth,
                totalDurationMs = totalDuration,
                dailyAverageMs = if (daysInMonth > 0) totalDuration / daysInMonth else 0L,
                mostUsedApp = appSummaries.firstOrNull(),
                categorySummaries = categorySummaries
            )
        }
    }
}
