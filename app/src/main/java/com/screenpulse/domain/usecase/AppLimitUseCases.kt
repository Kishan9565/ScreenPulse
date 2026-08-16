package com.screenpulse.domain.usecase

import com.screenpulse.domain.model.AppLimit
import com.screenpulse.domain.model.AppLimitStatus
import com.screenpulse.domain.repository.AppLimitRepository
import com.screenpulse.domain.repository.UsageRepository
import com.screenpulse.core.util.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject

class GetAppLimitStatusesUseCase @Inject constructor(
    private val limitRepository: AppLimitRepository,
    private val usageRepository: UsageRepository,
    private val sessionManager: SessionManager
) {
    operator fun invoke(): Flow<List<AppLimitStatus>> {
        val today = getStartOfDay()
        return combine(
            limitRepository.getAllLimits(),
            usageRepository.getDailyUsage(today),
            sessionManager.activeSession
        ) { limits, dailyUsage, activeSession ->
            limits.map { limit ->
                var usedDuration = dailyUsage
                    .filter { it.packageName == limit.packageName }
                    .sumOf { it.duration }
                
                if (activeSession?.packageName == limit.packageName) {
                    usedDuration += activeSession.durationSeconds * 1000
                }

                AppLimitStatus(
                    appLimit = limit,
                    usedDurationMs = usedDuration,
                    isLimitReached = limit.isEnabled && usedDuration >= limit.limitDurationMs,
                    isWarningReached = limit.isEnabled && limit.warningThresholdMs > 0 && usedDuration >= limit.warningThresholdMs
                )
            }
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
}

class SaveAppLimitUseCase @Inject constructor(
    private val repository: AppLimitRepository
) {
    suspend operator fun invoke(limit: AppLimit) {
        repository.saveLimit(limit)
    }
}

class DeleteAppLimitUseCase @Inject constructor(
    private val repository: AppLimitRepository
) {
    suspend operator fun invoke(packageName: String) {
        repository.deleteLimit(packageName)
    }
}
