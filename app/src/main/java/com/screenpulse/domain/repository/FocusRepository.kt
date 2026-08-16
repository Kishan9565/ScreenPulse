package com.screenpulse.domain.repository

import com.screenpulse.data.local.entity.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

interface FocusRepository {
    fun getAllFocusSessions(): Flow<List<FocusSessionEntity>>
    suspend fun saveFocusSession(session: FocusSessionEntity)
    fun getTotalFocusTime(): Flow<Long>
}