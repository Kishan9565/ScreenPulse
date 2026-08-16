package com.screenpulse.domain.usecase

import com.screenpulse.data.local.entity.FocusSessionEntity
import com.screenpulse.domain.repository.FocusRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetFocusHistoryUseCase @Inject constructor(
    private val repository: FocusRepository
) {
    operator fun invoke(): Flow<List<FocusSessionEntity>> = repository.getAllFocusSessions()
}

class SaveFocusSessionUseCase @Inject constructor(
    private val repository: FocusRepository
) {
    suspend operator fun invoke(
        startTime: Long,
        endTime: Long,
        durationMs: Long,
        selectedApps: List<String>,
        isCompleted: Boolean,
        isInterrupted: Boolean
    ) {
        val entity = FocusSessionEntity(
            startTime = startTime,
            endTime = endTime,
            durationMs = durationMs,
            selectedApps = selectedApps.joinToString(","),
            isCompleted = isCompleted,
            isInterrupted = isInterrupted
        )
        repository.saveFocusSession(entity)
    }
}

class GetTotalFocusTimeUseCase @Inject constructor(
    private val repository: FocusRepository
) {
    operator fun invoke(): Flow<Long> = repository.getTotalFocusTime()
}
