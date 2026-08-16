package com.screenpulse.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.screenpulse.data.local.entity.UsageSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsageSession(session: UsageSessionEntity)

    @Query("SELECT * FROM usage_sessions WHERE date = :date")
    fun getSessionsByDate(date: Long): Flow<List<UsageSessionEntity>>

    @Query("SELECT * FROM usage_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<UsageSessionEntity>>

    @Query("DELETE FROM usage_sessions")
    suspend fun deleteAll()
}