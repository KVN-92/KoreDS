package com.example.feature.gamecompanion

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

/**
 * Single historical attempt duration for a speedrun segment (mirrors LiveSplit <SegmentHistory><Time id="...">).
 */
@Immutable
@JsonClass(generateAdapter = true)
data class SpeedrunSegmentHistoryEntry(
    val attemptId: Int = 1,
    val timeMs: Long? = null
)

/**
 * Core LiveSplit-compatible run snapshot representing a game's speedrun metadata and segments.
 * Mirrors LiveSplit's core schema: gameName, categoryName, attemptCount, offset, and segments.
 */
@Immutable
data class SpeedrunRunData(
    val gameName: String = "",
    val categoryName: String = "Any%",
    val attemptCount: Int = 0,
    val offsetMs: Long = 0L,
    val segments: List<SpeedrunSplit> = emptyList()
) {
    val personalBestTotalMs: Long?
        get() = segments.lastOrNull()?.pbSplitTimeMs

    val sumOfBestMs: Long?
        get() {
            if (segments.isEmpty()) return null
            if (segments.any { it.bestSegmentMs == null }) return null
            return segments.sumOf { it.bestSegmentMs ?: 0L }
        }
}

/**
 * On-the-fly casual lap recorded in Simple Splitter Mode.
 */
@Immutable
data class SimpleTimerLap(
    val lapNumber: Int,
    val lapDurationMs: Long,
    val cumulativeMs: Long
)

/**
 * Real-time pace delta computed while the stopwatch is ticking.
 */
@Immutable
data class SpeedrunLiveDelta(
    val deltaMs: Long,
    val isAhead: Boolean,
    val isGoldPace: Boolean
)

/**
 * Pure LiveSplit + Simple Casual Lap timer engine.
 * Handles signed start offsets, Skip Segment, Undo Split (including after finish or skip),
 * live ticking PB/Gold deltas, auto-updating PB/Best Segments (with slower-PB overwrite prompt),
 * and unlimited on-the-fly casual laps with promotion into real Pro splits.
 */
object SpeedrunEngine {

    fun defaultRunData(defaultGameName: String = ""): SpeedrunRunData = SpeedrunRunData(
        gameName = defaultGameName.trim(),
        categoryName = "Any%",
        attemptCount = 0,
        offsetMs = 0L,
        segments = CompanionProfileRules.defaultStarterSpeedrunSplits()
    )

    /**
     * Computes live running delta against either Personal Best cumulative time or Best Segments sum
     * for the currently active segment.
     */
    fun computeLiveDelta(
        splits: List<SpeedrunSplit>,
        state: SpeedrunLiveState,
        compareAgainstBestSegments: Boolean = false
    ): SpeedrunLiveDelta? {
        if (splits.isEmpty()) return null
        if (state.status != SpeedrunRunStatus.RUNNING && state.status != SpeedrunRunStatus.PAUSED) {
            return null
        }
        val idx = state.currentSplitIndex
        if (idx !in splits.indices) return null
        if (state.elapsedMs < 0L) return null // Still in negative start-offset countdown

        val currentSplit = splits[idx]
        val prevTimedCumulative = state.recordedSplits.lastOrNull { !it.isSkipped }?.cumulativeMs ?: 0L
        val currentSegmentElapsed = (state.elapsedMs - prevTimedCumulative).coerceAtLeast(0L)
        val hasPrecedingSkip = state.recordedSplits.lastOrNull()?.isSkipped == true

        val targetCumulative: Long? = if (compareAgainstBestSegments) {
            val slice = splits.take(idx + 1)
            if (slice.all { it.bestSegmentMs != null }) slice.sumOf { it.bestSegmentMs ?: 0L } else null
        } else {
            currentSplit.pbSplitTimeMs
        }

        val deltaMs = targetCumulative?.let { state.elapsedMs - it } ?: return null
        val bestSeg = currentSplit.bestSegmentMs
        val isGoldPace = !hasPrecedingSkip &&
            bestSeg != null &&
            currentSegmentElapsed < bestSeg &&
            deltaMs <= 0L

        return SpeedrunLiveDelta(
            deltaMs = deltaMs,
            isAhead = deltaMs <= 0L,
            isGoldPace = isGoldPace
        )
    }

    /**
     * Computes Possible Time Save for the current segment: (PB segment time - Best Segment time).
     */
    fun computePossibleTimeSaveMs(splits: List<SpeedrunSplit>, currentIndex: Int): Long? {
        if (currentIndex !in splits.indices) return null
        val current = splits[currentIndex]
        val pbCum = current.pbSplitTimeMs ?: return null
        val prevPbCum = if (currentIndex == 0) 0L else splits[currentIndex - 1].pbSplitTimeMs ?: return null
        val pbSegment = (pbCum - prevPbCum).coerceAtLeast(0L)
        val bestSegment = current.bestSegmentMs ?: return null
        return (pbSegment - bestSegment).coerceAtLeast(0L)
    }

    /**
     * Records a timed split on the current segment, computes cumulative delta vs PB and Gold status,
     * and determines finish behavior:
     * - Faster than PB (or first completed PB): auto-saves PB & Best Segments (autoSavedNewPbMs set).
     * - Slower than existing PB: keeps existing PB by default and sets pendingPbSave (overwrite prompt).
     */
    fun recordSplit(
        splits: List<SpeedrunSplit>,
        state: SpeedrunLiveState,
        elapsedMs: Long,
        previousPbMs: Long?
    ): SpeedrunLiveState {
        if (splits.isEmpty()) return state
        if (state.status != SpeedrunRunStatus.RUNNING) return state
        val index = state.currentSplitIndex
        if (index !in splits.indices) return state

        val lastTimedCumulative = state.recordedSplits.lastOrNull { !it.isSkipped }?.cumulativeMs ?: 0L
        val safeElapsed = elapsedMs.coerceAtLeast(lastTimedCumulative).coerceAtLeast(0L)
        val split = splits[index]
        val prevWasSkipped = state.recordedSplits.lastOrNull()?.isSkipped == true
        val segmentMs: Long? = if (prevWasSkipped) null else (safeElapsed - lastTimedCumulative).coerceAtLeast(0L)
        val deltaVsPb = split.pbSplitTimeMs?.let { safeElapsed - it }
        val isGold = segmentMs != null && split.bestSegmentMs != null && segmentMs < split.bestSegmentMs

        val recorded = SpeedrunRecordedSplit(
            splitId = split.id,
            cumulativeMs = safeElapsed,
            segmentMs = segmentMs,
            deltaVsPbMs = deltaVsPb,
            isGoldSegment = isGold,
            isSkipped = false
        )
        val updatedRecorded = state.recordedSplits + recorded
        val nextIndex = index + 1
        val finished = nextIndex >= splits.size

        var autoSavedNewPb: PendingPbSavePrompt? = null
        var overwritePrompt: PendingPbSavePrompt? = null
        if (finished) {
            val isFasterOrFirst = previousPbMs == null || safeElapsed < previousPbMs
            if (isFasterOrFirst) {
                autoSavedNewPb = PendingPbSavePrompt(
                    finalTimeMs = safeElapsed,
                    previousPbMs = previousPbMs,
                    improvedByMs = previousPbMs?.let { it - safeElapsed },
                    isFasterThanPb = true
                )
            } else {
                overwritePrompt = PendingPbSavePrompt(
                    finalTimeMs = safeElapsed,
                    previousPbMs = previousPbMs,
                    improvedByMs = previousPbMs - safeElapsed,
                    isFasterThanPb = false
                )
            }
        }

        return state.copy(
            status = if (finished) SpeedrunRunStatus.FINISHED else SpeedrunRunStatus.RUNNING,
            elapsedMs = safeElapsed,
            currentSplitIndex = nextIndex.coerceAtMost(splits.size),
            recordedSplits = updatedRecorded,
            pendingPbSave = overwritePrompt,
            lastAutoSavedPb = autoSavedNewPb
        )
    }

    /**
     * Skips the current segment (LiveSplit semantics): advances index without recording a split time
     * so cumulative PB delta on later splits remains accurate while protecting Best Segments from
     * merged-segment corruption. Cannot skip the final segment (finishing requires a real split).
     */
    fun skipSegment(
        splits: List<SpeedrunSplit>,
        state: SpeedrunLiveState
    ): SpeedrunLiveState {
        if (splits.size <= 1) return state
        if (state.status != SpeedrunRunStatus.RUNNING && state.status != SpeedrunRunStatus.PAUSED) {
            return state
        }
        val index = state.currentSplitIndex
        if (index !in 0 until splits.lastIndex) return state

        val split = splits[index]
        val skipped = SpeedrunRecordedSplit(
            splitId = split.id,
            cumulativeMs = null,
            segmentMs = null,
            deltaVsPbMs = null,
            isGoldSegment = false,
            isSkipped = true
        )
        return state.copy(
            currentSplitIndex = index + 1,
            recordedSplits = state.recordedSplits + skipped
        )
    }

    /**
     * Undoes the most recent split or skipped segment. If the run had just finished, resumes running.
     */
    fun undoLastSplit(state: SpeedrunLiveState): SpeedrunLiveState {
        if (state.recordedSplits.isEmpty()) return state
        val trimmed = state.recordedSplits.dropLast(1)
        val restoredStatus = when (state.status) {
            SpeedrunRunStatus.FINISHED -> SpeedrunRunStatus.RUNNING
            else -> state.status
        }
        return state.copy(
            status = restoredStatus,
            currentSplitIndex = trimmed.size,
            recordedSplits = trimmed,
            pendingPbSave = null,
            lastAutoSavedPb = null
        )
    }

    /**
     * Applies a completed run as the new Personal Best, updating PB cumulative splits,
     * Gold Best Segments, and appending SegmentHistory entries for this attempt.
     */
    fun applySavedPbToSplits(
        splits: List<SpeedrunSplit>,
        recordedSplits: List<SpeedrunRecordedSplit>,
        attemptId: Int = 1
    ): List<SpeedrunSplit> {
        val byId = recordedSplits.associateBy { it.splitId }
        return splits.map { split ->
            val rec = byId[split.id] ?: return@map split
            val segMs = rec.segmentMs
            val bestSeg = if (segMs != null) {
                split.bestSegmentMs?.let { minOf(it, segMs) } ?: segMs
            } else {
                split.bestSegmentMs
            }
            val updatedHistory = if (attemptId > 0) {
                (split.segmentHistory + SpeedrunSegmentHistoryEntry(attemptId = attemptId, timeMs = segMs))
                    .takeLast(50)
            } else {
                split.segmentHistory
            }
            split.copy(
                bestSegmentMs = bestSeg,
                pbSplitTimeMs = rec.cumulativeMs,
                segmentHistory = updatedHistory
            )
        }
    }

    /**
     * Updates only improved Gold Best Segments and appends SegmentHistory without overwriting PB.
     */
    fun applyBestSegmentsOnly(
        splits: List<SpeedrunSplit>,
        recordedSplits: List<SpeedrunRecordedSplit>,
        attemptId: Int = 1
    ): List<SpeedrunSplit> {
        val byId = recordedSplits.associateBy { it.splitId }
        return splits.map { split ->
            val rec = byId[split.id] ?: return@map split
            val segMs = rec.segmentMs
            val bestSeg = if (segMs != null) {
                split.bestSegmentMs?.let { minOf(it, segMs) } ?: segMs
            } else {
                split.bestSegmentMs
            }
            val updatedHistory = if (attemptId > 0) {
                (split.segmentHistory + SpeedrunSegmentHistoryEntry(attemptId = attemptId, timeMs = segMs))
                    .takeLast(50)
            } else {
                split.segmentHistory
            }
            split.copy(
                bestSegmentMs = bestSeg,
                segmentHistory = updatedHistory
            )
        }
    }

    // ── Simple Splitter Casual Mode (Unlimited On-the-Fly Laps) ──

    fun recordSimpleLap(
        state: SpeedrunLiveState,
        elapsedMs: Long
    ): SpeedrunLiveState {
        if (state.status != SpeedrunRunStatus.RUNNING) return state
        val prevCum = state.simpleLaps.lastOrNull()?.cumulativeMs ?: 0L
        val safeElapsed = elapsedMs.coerceAtLeast(prevCum).coerceAtLeast(0L)
        val lapDuration = (safeElapsed - prevCum).coerceAtLeast(0L)
        val nextLap = SimpleTimerLap(
            lapNumber = state.simpleLaps.size + 1,
            lapDurationMs = lapDuration,
            cumulativeMs = safeElapsed
        )
        return state.copy(
            elapsedMs = safeElapsed,
            simpleLaps = state.simpleLaps + nextLap
        )
    }

    fun fastestSimpleLapNumber(laps: List<SimpleTimerLap>): Int? {
        if (laps.size < 2) return laps.firstOrNull()?.lapNumber
        return laps.minByOrNull { it.lapDurationMs }?.lapNumber
    }

    /**
     * Promotes casual Simple Mode laps into real named Pro LiveSplit segments with PB & Best Segment times.
     */
    fun promoteSimpleLapsToSplits(laps: List<SimpleTimerLap>): List<SpeedrunSplit> {
        return laps.map { lap ->
            SpeedrunSplit(
                id = UUID.randomUUID().toString(),
                name = "Lap ${lap.lapNumber}",
                bestSegmentMs = lap.lapDurationMs,
                pbSplitTimeMs = lap.cumulativeMs,
                segmentHistory = listOf(
                    SpeedrunSegmentHistoryEntry(attemptId = 1, timeMs = lap.lapDurationMs)
                )
            )
        }
    }

    /**
     * Formats signed stopwatch time (including negative countdown start offsets like "-00:04.50").
     */
    fun formatSignedStopwatch(ms: Long, showCentiseconds: Boolean = true): String {
        return if (ms < 0L) {
            "-${CompanionProfileRules.formatSpeedrunTime(abs(ms), showCentiseconds)}"
        } else {
            CompanionProfileRules.formatSpeedrunTime(ms, showCentiseconds)
        }
    }

    /**
     * Parses friendly user-entered time strings ("45.20", "1:23.45", "01:02:03.45", "-00:05.00") into ms.
     * Returns null if blank or unparseable.
     */
    fun parseFlexibleTimeMs(raw: String, allowNegative: Boolean = false): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val isNegative = trimmed.startsWith("-")
        if (isNegative && !allowNegative) return null
        val clean = if (isNegative || trimmed.startsWith("+")) trimmed.substring(1).trim() else trimmed
        if (clean.isEmpty()) return null

        val parts = clean.split(':')
        if (parts.size !in 1..3) return null

        val secAndFrac = parts.last().split('.')
        if (secAndFrac.size > 2) return null
        val seconds = secAndFrac[0].toLongOrNull() ?: return null
        if (seconds < 0L) return null

        val millis = if (secAndFrac.size == 2 && secAndFrac[1].isNotEmpty()) {
            val digits = secAndFrac[1].filter { it.isDigit() }
            if (digits.isEmpty()) 0L
            else digits.take(3).padEnd(3, '0').toLongOrNull() ?: return null
        } else {
            0L
        }

        val minutes = when (parts.size) {
            2 -> parts[0].toLongOrNull() ?: return null
            3 -> parts[1].toLongOrNull() ?: return null
            else -> 0L
        }
        val hours = if (parts.size == 3) parts[0].toLongOrNull() ?: return null else 0L
        if (minutes < 0L || hours < 0L) return null

        val totalMs = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L + millis
        return if (isNegative) -totalMs else totalMs
    }

    fun formatEditableTime(ms: Long?, allowNegative: Boolean = false): String {
        if (ms == null) return ""
        val sign = if (allowNegative && ms < 0L) "-" else ""
        val absMs = abs(ms)
        val totalSec = absMs / 1000L
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        val centis = (absMs % 1000L) / 10L
        return if (hours > 0L) {
            String.format(Locale.US, "%s%d:%02d:%02d.%02d", sign, hours, mins, secs, centis)
        } else {
            String.format(Locale.US, "%s%02d:%02d.%02d", sign, mins, secs, centis)
        }
    }
}
