package com.screenpulse.data.repository

import com.screenpulse.data.local.dao.AppLimitDao
import com.screenpulse.data.local.entity.AppLimitEntity
import com.screenpulse.domain.model.AppLimit
import com.screenpulse.domain.repository.AppLimitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AppLimitRepositoryImpl @Inject constructor(
    private val dao: AppLimitDao
) : AppLimitRepository {

    override fun getAllLimits(): Flow<List<AppLimit>> {
        return dao.getAllLimits().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getLimitForApp(packageName: String): AppLimit? {
        return dao.getLimitForApp(packageName)?.toDomain()
    }

    override suspend fun saveLimit(limit: AppLimit) {
        dao.insertLimit(limit.toEntity())
    }

    override suspend fun deleteLimit(packageName: String) {
        val limit = dao.getLimitForApp(packageName)
        if (limit != null) {
            dao.deleteLimit(limit)
        }
    }

    private fun AppLimitEntity.toDomain() = AppLimit(
        packageName = packageName,
        limitDurationMs = limitDurationMs,
        isEnabled = isEnabled,
        warningThresholdMs = warningThresholdMs
    )

    private fun AppLimit.toEntity() = AppLimitEntity(
        packageName = packageName,
        limitDurationMs = limitDurationMs,
        isEnabled = isEnabled,
        warningThresholdMs = warningThresholdMs
    )
}