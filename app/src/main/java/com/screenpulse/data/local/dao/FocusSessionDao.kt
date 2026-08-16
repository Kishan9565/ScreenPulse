package com.screenpulse.data.local.dao

import androidx.room.*
import com.screenpulse.data.local.entity.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startTime DESC")
    fun getAllFocusSessions(): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity)

    @Query("SELECT SUM(durationMs) FROM focus_sessions WHERE isCompleted = 1")
    fun getTotalFocusTime(): Flow<Long?>

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()
}