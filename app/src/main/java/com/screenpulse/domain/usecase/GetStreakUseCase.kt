package com.screenpulse.domain.usecase

import com.screenpulse.domain.model.StreakStatus
import com.screenpulse.domain.repository.UsageRepository
import com.screenpulse.data.preferences.UserPreferencesManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar
import javax.inject.Inject

class GetStreakUseCase @Inject constructor(
    private val usageRepository: UsageRepository,
    private val preferencesManager: UserPreferencesManager
) {
    operator fun invoke(): Flow<StreakStatus> {
        return combine(
            usageRepository.getAllUsage(),
            preferencesManager.dailyScreenTimeGoal
        ) { allSessions, dailyGoalMs ->
            val dailyTotals = allSessions.groupBy { it.date }
                .mapValues { entry -> entry.value.sumOf { it.duration } }
            
            val today = getStartOfDay(System.currentTimeMillis())
            var currentStreak = 0
            var longestStreak = 0
            var tempStreak = 0
            
            // Check today's progress
            val todayUsage = dailyTotals[today] ?: 0L
            val isGoalAchievedToday = todayUsage <= dailyGoalMs && todayUsage > 0
            
            // Calculate current streak (backwards from yesterday)
            val yesterday = today - (24 * 60 * 60 * 1000L)
            var checkDate = yesterday
            
            while (dailyTotals.containsKey(checkDate)) {
                val usage = dailyTotals[checkDate] ?: 0L
                if (usage <= dailyGoalMs && usage > 0) {
                    currentStreak++
                    checkDate -= (24 * 60 * 60 * 1000L)
                } else {
                    break
                }
            }
            
            if (isGoalAchievedToday) {
                currentStreak++
            }

            // Calculate longest streak (all time)
            val allDates = dailyTotals.keys.sorted()
            if (allDates.isNotEmpty()) {
                var prevDate = allDates.first()
                if ((dailyTotals[prevDate] ?: 0L) <= dailyGoalMs) tempStreak = 1
                longestStreak = tempStreak
                
                for (i in 1 until allDates.size) {
                    val currDate = allDates[i]
                    val usage = dailyTotals[currDate] ?: 0L
                    
                    if (currDate == prevDate + (24 * 60 * 60 * 1000L)) {
                        if (usage <= dailyGoalMs && usage > 0) {
                            tempStreak++
                        } else {
                            tempStreak = 0
                        }
                    } else {
                        tempStreak = if (usage <= dailyGoalMs && usage > 0) 1 else 0
                    }
                    if (tempStreak > longestStreak) longestStreak = tempStreak
                    prevDate = currDate
                }
            }

            StreakStatus(
                currentStreak = currentStreak,
                longestStreak = longestStreak,
                isGoalAchievedToday = isGoalAchievedToday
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
