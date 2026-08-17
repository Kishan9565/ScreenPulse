package com.screenpulse.core.util

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ForegroundAppDetector @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private var lastProcessedTimestamp = System.currentTimeMillis()
    private var lastKnownForegroundPackage: String? = null

    fun getForegroundPackage(): String? {
        val now = System.currentTimeMillis()
        // Query events from the last processed position to now.
        // We use a 1-second overlap to ensure no events are missed due to timestamp precision.
        val start = if (lastProcessedTimestamp > 0) lastProcessedTimestamp - 1000 else now - 10000
        val events = usageStatsManager.queryEvents(start, now)
        
        val event = UsageEvents.Event()
        var latestPackage: String? = lastKnownForegroundPackage
        var maxEventTimestamp = lastProcessedTimestamp

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.timeStamp > maxEventTimestamp) {
                maxEventTimestamp = event.timeStamp
            }
            
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED,
                UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    latestPackage = event.packageName
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                    if (latestPackage == event.packageName) {
                        latestPackage = null
                    }
                }
            }
        }

        lastProcessedTimestamp = maxEventTimestamp
        lastKnownForegroundPackage = latestPackage
        return latestPackage
    }
}
