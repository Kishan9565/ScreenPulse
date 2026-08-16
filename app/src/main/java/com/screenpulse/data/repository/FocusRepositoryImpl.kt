package com.screenpulse.data.repository

import com.screenpulse.data.local.dao.FocusSessionDao
import com.screenpulse.data.local.entity.FocusSessionEntity
import com.screenpulse.domain.repository.FocusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class FocusRepositoryImpl @Inject constructor(
    private val dao: FocusSessionDao
) : FocusRepository {
    override fun getAllFocusSessions(): Flow<List<FocusSessionEntity>> = dao.getAllFocusSessions()

    override suspend fun saveFocusSession(session: FocusSessionEntity) {
        dao.insertFocusSession(session)
    }

    override fun getTotalFocusTime(): Flow<Long> = dao.getTotalFocusTime().map { it ?: 0L }
}