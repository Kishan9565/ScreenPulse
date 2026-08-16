package com.screenpulse.domain.usecase

import com.screenpulse.domain.model.*
import java.util.Calendar
import javax.inject.Inject

class UsageInsightGenerator @Inject constructor() {

    fun generateInsights(
        todaySummary: DailyUsageSummary,
        yesterdaySummary: DailyUsageSummary?,
        weeklySummary: WeeklyUsageSummary,
        streakStatus: StreakStatus,
        goalMs: Long
    ): List<UsageInsight> {
        val insights = mutableListOf<UsageInsight>()

        // 1. Goal Progress Insight
        if (todaySummary.totalDurationMs > goalMs) {
            val overMs = todaySummary.totalDurationMs - goalMs
            insights.add(
                UsageInsight(
                    title = "Goal Exceeded",
                    description = "You're ${formatDuration(overMs)} over your daily goal.",
                    priority = InsightPriority.HIGH,
                    type = "GOAL_EXCEEDED"
                )
            )
        } else if (todaySummary.totalDurationMs > goalMs * 0.9) {
            insights.add(
                UsageInsight(
                    title = "Almost There",
                    description = "You're very close to reaching your daily goal.",
                    priority = InsightPriority.MEDIUM,
                    type = "GOAL_NEAR"
                )
            )
        }

        // 2. Comparison with Yesterday
        yesterdaySummary?.let { yesterday ->
            if (todaySummary.totalDurationMs < yesterday.totalDurationMs * 0.8 && todaySummary.totalDurationMs > 0) {
                val reduction = ((yesterday.totalDurationMs - todaySummary.totalDurationMs).toDouble() / yesterday.totalDurationMs * 100).toInt()
                insights.add(
                    UsageInsight(
                        title = "Great Progress!",
                        description = "Your screen time is $reduction% lower than yesterday.",
                        priority = InsightPriority.HIGH,
                        type = "USAGE_REDUCTION"
                    )
                )
            }
        }

        // 3. Most Used App
        todaySummary.mostUsedApp?.let { mostUsed ->
            insights.add(
                UsageInsight(
                    title = "Most Used Today",
                    description = "${mostUsed.appName} is your most-used app at ${formatDuration(mostUsed.totalDurationMs)}.",
                    priority = InsightPriority.MEDIUM,
                    type = "MOST_USED"
                )
            )
        }

        // 4. Streak Insight
        if (streakStatus.currentStreak >= 3) {
            insights.add(
                UsageInsight(
                    title = "${streakStatus.currentStreak} Day Streak!",
                    description = "You're building a healthy habit. Keep it going!",
                    priority = InsightPriority.MEDIUM,
                    type = "STREAK"
                )
            )
        }

        // 5. Weekly Comparison
        if (todaySummary.totalDurationMs > weeklySummary.dailyAverageMs * 1.5 && weeklySummary.dailyAverageMs > 0) {
            insights.add(
                UsageInsight(
                    title = "High Usage",
                    description = "Your usage today is significantly higher than your weekly average.",
                    priority = InsightPriority.MEDIUM,
                    type = "WEEKLY_HIGH"
                )
            )
        }

        return insights.sortedByDescending { it.priority }
    }

    private fun formatDuration(ms: Long): String {
        val mins = ms / (1000 * 60)
        val hrs = mins / 60
        return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
    }
}
