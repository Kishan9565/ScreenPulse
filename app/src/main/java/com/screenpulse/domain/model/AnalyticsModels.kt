package com.screenpulse.domain.model

data class AppUsageSummary(
    val packageName: String,
    val appName: String,
    val totalDurationMs: Long,
    val sessionCount: Int,
    val lastUsed: Long,
    val firstUsed: Long = 0L,
    val longestSessionMs: Long = 0L,
    val category: String = "Other"
)

data class DailyUsageSummary(
    val date: Long,
    val totalDurationMs: Long,
    val appSummaries: List<AppUsageSummary>,
    val categorySummaries: Map<String, Long>,
    val mostUsedApp: AppUsageSummary?,
    val sessionCount: Int,
    val averageSessionDurationMs: Long,
    val longestSessionDurationMs: Long
)

data class WeeklyUsageSummary(
    val startDate: Long,
    val endDate: Long,
    val totalDurationMs: Long,
    val dailyAverageMs: Long,
    val mostUsedApp: AppUsageSummary?,
    val dayWiseUsage: Map<Int, Long>, // Calendar.DAY_OF_WEEK to duration
    val categorySummaries: Map<String, Long>
)

data class MonthlyUsageSummary(
    val startDate: Long,
    val endDate: Long,
    val totalDurationMs: Long,
    val dailyAverageMs: Long,
    val mostUsedApp: AppUsageSummary?,
    val categorySummaries: Map<String, Long>
)

data class AppLimit(
    val packageName: String,
    val limitDurationMs: Long,
    val isEnabled: Boolean,
    val warningThresholdMs: Long
)

data class AppLimitStatus(
    val appLimit: AppLimit,
    val usedDurationMs: Long,
    val isLimitReached: Boolean,
    val isWarningReached: Boolean
)

data class StreakStatus(
    val currentStreak: Int,
    val longestStreak: Int,
    val isGoalAchievedToday: Boolean
)

enum class InsightPriority { LOW, MEDIUM, HIGH }

data class UsageInsight(
    val title: String,
    val description: String,
    val priority: InsightPriority,
    val type: String // e.g., "USAGE_REDUCTION", "MOST_USED", "GOAL_REACHED"
)
