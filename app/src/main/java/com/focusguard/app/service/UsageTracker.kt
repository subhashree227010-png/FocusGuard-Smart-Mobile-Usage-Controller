package com.focusguard.app.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build

/**
 * Detects which app is currently in the foreground using UsageStatsManager usage events (FR-20).
 * Privacy note: only reads package name & foreground event type — never screen content, URLs, or searches.
 */
class UsageTracker(private val context: Context) {

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    private var lastKnownForegroundPackage: String? = null
    private var lastQueryEndMillis: Long = 0L

    fun queryCurrentForegroundPackage(nowMillis: Long): String? {
        val manager = usageStatsManager ?: return null
        val startMillis = if (lastQueryEndMillis > 0L) {
            (lastQueryEndMillis - 1500L).coerceAtLeast(nowMillis - 120_000L)
        } else {
            nowMillis - 120_000L
        }

        val events = runCatching {
            manager.queryEvents(startMillis, nowMillis)
        }.getOrNull() ?: return lastKnownForegroundPackage

        val event = UsageEvents.Event()
        var latestPackage = lastKnownForegroundPackage
        var latestTime = -1L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResume = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            } else {
                @Suppress("DEPRECATION")
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            }
            if (isResume && event.timeStamp >= latestTime && !event.packageName.isNullOrBlank()) {
                latestTime = event.timeStamp
                latestPackage = event.packageName
            }
        }

        lastKnownForegroundPackage = latestPackage
        lastQueryEndMillis = nowMillis
        return latestPackage
    }

    fun resetCache() {
        lastKnownForegroundPackage = null
        lastQueryEndMillis = 0L
    }
}
