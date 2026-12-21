package com.example.system

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

data class ActiveGameSession(
    val gameId: String,
    val consoleSlug: String,
    val targetPackage: String,
    val startedAtMs: Long
)

data class UsageEventSample(
    val packageName: String,
    val eventType: Int,
    val timestampMs: Long
)

class PlaytimeTracker(private val context: Context) {

    fun measureForegroundDurationMs(
        targetPackage: String,
        startMs: Long,
        endMs: Long
    ): Long {
        if (targetPackage.isBlank() || endMs <= startMs) return 0L
        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return 0L

        val events = runCatching {
            val windowStart = (startMs - 5_000L).coerceAtLeast(0L)
            usageStatsManager.queryEvents(windowStart, endMs)
        }.getOrNull() ?: return 0L

        val samples = mutableListOf<UsageEventSample>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            samples += UsageEventSample(
                packageName = pkg,
                eventType = event.eventType,
                timestampMs = event.timeStamp
            )
        }
        return computeDurationFromEvents(samples, targetPackage, startMs, endMs)
    }

    companion object {
        private const val EVENT_RESUMED = 1 // UsageEvents.Event.ACTIVITY_RESUMED / MOVE_TO_FOREGROUND
        private const val EVENT_PAUSED = 2  // UsageEvents.Event.ACTIVITY_PAUSED / MOVE_TO_BACKGROUND
        private const val EVENT_STOPPED = 23 // UsageEvents.Event.ACTIVITY_STOPPED

        fun computeDurationFromEvents(
            events: List<UsageEventSample>,
            targetPackage: String,
            startMs: Long,
            endMs: Long
        ): Long {
            if (targetPackage.isBlank() || endMs <= startMs) return 0L
            var totalMs = 0L
            var activeStart: Long? = null

            for (sample in events.sortedBy { it.timestampMs }) {
                if (sample.packageName != targetPackage) continue
                val clampedTs = sample.timestampMs.coerceIn(startMs, endMs)
                when (sample.eventType) {
                    EVENT_RESUMED -> {
                        if (activeStart == null) {
                            activeStart = clampedTs
                        }
                    }
                    EVENT_PAUSED, EVENT_STOPPED -> {
                        val started = activeStart
                        if (started != null && clampedTs > started) {
                            totalMs += (clampedTs - started)
                        }
                        activeStart = null
                    }
                }
            }

            val danglingStart = activeStart
            if (danglingStart != null && endMs > danglingStart) {
                totalMs += (endMs - danglingStart)
            }
            return totalMs.coerceIn(0L, endMs - startMs)
        }

        fun formatPlayTime(totalMs: Long): String {
            if (totalMs <= 0L) return ""
            val totalMinutes = totalMs / 60_000L
            if (totalMinutes < 1L) return "< 1m"
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            return when {
                hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
                hours > 0L -> "${hours}h"
                else -> "${minutes}m"
            }
        }
    }
}
