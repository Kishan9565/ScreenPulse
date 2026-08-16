package com.screenpulse.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_limits")
data class AppLimitEntity(
    @PrimaryKey val packageName: String,
    val limitDurationMs: Long,
    val isEnabled: Boolean = true,
    val warningThresholdMs: Long = 0L
)
