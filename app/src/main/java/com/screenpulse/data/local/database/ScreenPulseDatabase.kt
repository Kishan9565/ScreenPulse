package com.screenpulse.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.screenpulse.data.local.dao.AppLimitDao
import com.screenpulse.data.local.dao.FocusSessionDao
import com.screenpulse.data.local.dao.UsageDao
import com.screenpulse.data.local.entity.AppLimitEntity
import com.screenpulse.data.local.entity.FocusSessionEntity
import com.screenpulse.data.local.entity.UsageSessionEntity

@Database(
    entities = [
        UsageSessionEntity::class,
        AppLimitEntity::class,
        FocusSessionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ScreenPulseDatabase : RoomDatabase() {
    abstract val usageDao: UsageDao
    abstract val appLimitDao: AppLimitDao
    abstract val focusSessionDao: FocusSessionDao

    companion object {
        const val DATABASE_NAME = "screenpulse_db"
    }
}