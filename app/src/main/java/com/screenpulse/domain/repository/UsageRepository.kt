package com.screenpulse.domain.repository

import com.screenpulse.domain.model.UsageSession
import kotlinx.coroutines.flow.Flow

interface UsageRepository {
    suspend fun saveUsageSession(session: UsageSession)
    fun getDailyUsage(date: Long): Flow<List<UsageSession>>
    fun getAllUsage(): Flow<List<UsageSession>>
}