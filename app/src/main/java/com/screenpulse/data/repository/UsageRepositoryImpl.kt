package com.screenpulse.data.repository

import com.screenpulse.data.local.dao.UsageDao
import com.screenpulse.data.local.entity.UsageSessionEntity
import com.screenpulse.domain.model.UsageSession
import com.screenpulse.domain.repository.UsageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class UsageRepositoryImpl @Inject constructor(
    private val dao: UsageDao
) : UsageRepository {

    override suspend fun saveUsageSession(session: UsageSession) {
        dao.insertUsageSession(session.toEntity())
    }

    override fun getDailyUsage(date: Long): Flow<List<UsageSession>> {
        return dao.getSessionsByDate(date).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getAllUsage(): Flow<List<UsageSession>> {
        return dao.getAllSessions().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    private fun UsageSession.toEntity() = UsageSessionEntity(
        id = id,
        packageName = packageName,
        appName = appName,
        startTime = startTime,
        endTime = endTime,
        duration = duration,
        date = date
    )

    private fun UsageSessionEntity.toDomain() = UsageSession(
        id = id,
        packageName = packageName,
        appName = appName,
        startTime = startTime,
        endTime = endTime,
        duration = duration,
        date = date
    )
}