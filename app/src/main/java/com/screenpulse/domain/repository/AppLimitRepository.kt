package com.screenpulse.domain.repository

import com.screenpulse.domain.model.AppLimit
import kotlinx.coroutines.flow.Flow

interface AppLimitRepository {
    fun getAllLimits(): Flow<List<AppLimit>>
    suspend fun getLimitForApp(packageName: String): AppLimit?
    suspend fun saveLimit(limit: AppLimit)
    suspend fun deleteLimit(packageName: String)
}