package com.screenpulse.domain.model

data class UsageSession(
    val id: Long = 0,
    val packageName: String,
    val appName: String,
    val startTime: Long,
    val endTime: Long,
    val duration: Long,
    val date: Long
)
