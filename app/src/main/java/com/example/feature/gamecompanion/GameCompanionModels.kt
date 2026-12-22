package com.example.feature.gamecompanion

import androidx.compose.runtime.Immutable
import com.example.data.local.GameCompanionProfileEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

const val MAX_CUSTOM_COMPANION_TABS = 4

enum class GameCompanionWidget(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    TROPHIES(
        id = "TROPHIES",
        label = "Trophies",
        shortLabel = "Trophies",
        subtitle = "Pin unlimited RetroAchievements targets with gold glow & 60s refresh"
    ),
    SPEEDRUN(
        id = "SPEEDRUN",
        label = "Speedrun Timer",
        shortLabel = "Speedrun",
        subtitle = "Centisecond stopwatch, editable splits, PB deltas & Gold segments"
    ),
    NOTES(
        id = "NOTES",
        label = "Notes & Checklists",
        shortLabel = "Notes",
        subtitle = "Scratchpad with session timestamps, Quick Tags & checklists"
    ),
    QUICK_APPS(
        id = "QUICK_APPS",
        label = "Quick Apps",
        shortLabel = "Apps",
        subtitle = "Pin any installed app to launch right onto the 2nd screen"
    ),
    WALKTHROUGH(
        id = "WALKTHROUGH",
        label = "Walkthrough Search",
        shortLabel = "Guides",
        subtitle = "Pre-scoped game guides on Google, GameFAQs, Wiki, YouTube & DDG"
    ),
    VITALS(
        id = "VITALS",
        label = "System Vitals",
        shortLabel = "Vitals",
        subtitle = "Session clock, playtime, battery, temp, RAM & OLED Dim toggle"
    );

    companion object {
        fun fromId(raw: String): GameCompanionWidget? =
            entries.firstOrNull { it.id.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class WalkthroughSearchEngine(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    GOOGLE("GOOGLE", "Google", "Google"),
    GAMEFAQS("GAMEFAQS", "GameFAQs", "GameFAQs"),
    STRATEGYWIKI("STRATEGYWIKI", "StrategyWiki", "Wiki"),
    YOUTUBE("YOUTUBE", "YouTube", "YouTube"),
    DUCKDUCKGO("DUCKDUCKGO", "DuckDuckGo", "DDG");

    fun buildSearchUrl(query: String): String {
        val clean = query.trim()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return when (this) {
            GOOGLE -> "https://www.google.com/search?q=$encoded"
            GAMEFAQS -> "https://gamefaqs.gamespot.com/search?game=$encoded"
            STRATEGYWIKI -> "https://strategywiki.org/w/index.php?search=$encoded"
            YOUTUBE -> "https://www.youtube.com/results?search_query=$encoded"
            DUCKDUCKGO -> "https://duckduckgo.com/?q=$encoded"
        }
    }

    companion object {
        fun fromId(raw: String?): WalkthroughSearchEngine =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: GOOGLE
    }
}

@Immutable
@JsonClass(generateAdapter = true)
data class CompanionChecklistItem(
    val id: String = "",
    val text: String = "",
    val isChecked: Boolean = false
)

@Immutable
@JsonClass(generateAdapter = true)
data class SpeedrunSplit(
    val id: String = "",
    val name: String = "",
    val bestSegmentMs: Long? = null,
    val pbSplitTimeMs: Long? = null
)

@Immutable
data class GameCompanionProfile(
    val gameId: String,
    val enabledWidgets: List<GameCompanionWidget> = emptyList(),
    val notesText: String = "",
    val checklist: List<CompanionChecklistItem> = emptyList(),
    val pinnedAchievementIds: Set<Int> = emptySet(),
    val pinnedAppPackages: List<String> = emptyList(),
    val speedrunSplits: List<SpeedrunSplit> = emptyList(),
    val speedrunPbMs: Long? = null,
    val speedrunAttempts: Int = 0,
    val updatedAt: Long = 0L
) {
    val canAddMoreTabs: Boolean
        get() = enabledWidgets.size < MAX_CUSTOM_COMPANION_TABS

    val remainingTabSlots: Int
        get() = (MAX_CUSTOM_COMPANION_TABS - enabledWidgets.size).coerceAtLeast(0)
}

enum class SpeedrunRunStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED
}

@Immutable
data class SpeedrunRecordedSplit(
    val splitId: String,
    val cumulativeMs: Long,
    val segmentMs: Long,
    val deltaVsPbMs: Long?,
    val isGoldSegment: Boolean
)

@Immutable
data class PendingPbSavePrompt(
    val finalTimeMs: Long,
    val previousPbMs: Long?,
    val improvedByMs: Long?
)

@Immutable
data class SpeedrunLiveState(
    val gameId: String? = null,
    val status: SpeedrunRunStatus = SpeedrunRunStatus.IDLE,
    val elapsedMs: Long = 0L,
    val currentSplitIndex: Int = 0,
    val recordedSplits: List<SpeedrunRecordedSplit> = emptyList(),
    val pendingPbSave: PendingPbSavePrompt? = null,
    val showResetConfirmDialog: Boolean = false
) {
    val isRunInProgress: Boolean
        get() = status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED
}

object CompanionProfileRules {
    val QUICK_NOTE_TAGS: List<String> = listOf("[Boss]", "[Secret]", "[Missable]", "[Code]")
    val WALKTHROUGH_QUICK_CHIPS: List<String> = listOf(
        "Walkthrough",
        "100% Guide",
        "Bosses",
        "Maps",
        "Secrets",
        "Cheats"
    )

    fun defaultStarterSpeedrunSplits(): List<SpeedrunSplit> = listOf(
        SpeedrunSplit(id = "starter_1", name = "Start"),
        SpeedrunSplit(id = "starter_2", name = "Midgame"),
        SpeedrunSplit(id = "starter_3", name = "Final Boss")
    )

    fun normalizeWidgets(widgets: List<GameCompanionWidget>): List<GameCompanionWidget> =
        widgets.distinct().take(MAX_CUSTOM_COMPANION_TABS)

    fun toggleWidget(
        current: List<GameCompanionWidget>,
        widget: GameCompanionWidget
    ): List<GameCompanionWidget> {
        val clean = normalizeWidgets(current)
        return if (widget in clean) {
            clean - widget
        } else if (clean.size < MAX_CUSTOM_COMPANION_TABS) {
            clean + widget
        } else {
            clean
        }
    }

    fun moveWidget(
        current: List<GameCompanionWidget>,
        fromIndex: Int,
        toIndex: Int
    ): List<GameCompanionWidget> {
        val clean = normalizeWidgets(current)
        if (fromIndex !in clean.indices || toIndex !in clean.indices || fromIndex == toIndex) {
            return clean
        }
        val mutable = clean.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun wrapPageIndex(currentIndex: Int, delta: Int, totalPages: Int): Int {
        if (totalPages <= 1) return 0
        val raw = (currentIndex + delta) % totalPages
        return if (raw < 0) raw + totalPages else raw
    }

    fun formatSpeedrunTime(ms: Long, showCentiseconds: Boolean = true): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val centis = (safe % 1000L) / 10L
        return if (hours > 0L) {
            if (showCentiseconds) {
                String.format(Locale.US, "%d:%02d:%02d.%02d", hours, minutes, seconds, centis)
            } else {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            }
        } else {
            if (showCentiseconds) {
                String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }
    }

    fun formatSplitDelta(deltaMs: Long, showCentiseconds: Boolean = true): String {
        val sign = if (deltaMs < 0L) "-" else "+"
        val absMs = abs(deltaMs)
        val totalSeconds = absMs / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val centis = (absMs % 1000L) / 10L
        return if (minutes > 0L) {
            if (showCentiseconds) {
                String.format(Locale.US, "%s%d:%02d.%02d", sign, minutes, seconds, centis)
            } else {
                String.format(Locale.US, "%s%d:%02d", sign, minutes, seconds)
            }
        } else {
            if (showCentiseconds) {
                String.format(Locale.US, "%s%02d.%02d", sign, seconds, centis)
            } else {
                String.format(Locale.US, "%s%02ds", sign, seconds)
            }
        }
    }

    fun formatSessionClock(elapsedMs: Long): String {
        val totalSeconds = (elapsedMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatLifetimePlaytime(totalMs: Long): String {
        val totalMinutes = (totalMs.coerceAtLeast(0L)) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            totalMinutes > 0L -> "${totalMinutes}m"
            totalMs > 0L -> "<1m"
            else -> "New"
        }
    }
}

object SpeedrunEngine {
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

        val safeElapsed = elapsedMs.coerceAtLeast(state.recordedSplits.lastOrNull()?.cumulativeMs ?: 0L)
        val split = splits[index]
        val prevCumulative = state.recordedSplits.lastOrNull()?.cumulativeMs ?: 0L
        val segmentMs = (safeElapsed - prevCumulative).coerceAtLeast(0L)
        val deltaVsPb = split.pbSplitTimeMs?.let { safeElapsed - it }
        val isGold = split.bestSegmentMs != null && segmentMs < split.bestSegmentMs

        val recorded = SpeedrunRecordedSplit(
            splitId = split.id,
            cumulativeMs = safeElapsed,
            segmentMs = segmentMs,
            deltaVsPbMs = deltaVsPb,
            isGoldSegment = isGold
        )
        val updatedRecorded = state.recordedSplits + recorded
        val nextIndex = index + 1
        val finished = nextIndex >= splits.size

        val pbPrompt = if (finished && (previousPbMs == null || safeElapsed < previousPbMs)) {
            PendingPbSavePrompt(
                finalTimeMs = safeElapsed,
                previousPbMs = previousPbMs,
                improvedByMs = previousPbMs?.let { it - safeElapsed }
            )
        } else {
            null
        }

        return state.copy(
            status = if (finished) SpeedrunRunStatus.FINISHED else SpeedrunRunStatus.RUNNING,
            elapsedMs = safeElapsed,
            currentSplitIndex = nextIndex.coerceAtMost(splits.size),
            recordedSplits = updatedRecorded,
            pendingPbSave = pbPrompt
        )
    }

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
            pendingPbSave = null
        )
    }

    fun applySavedPbToSplits(
        splits: List<SpeedrunSplit>,
        recordedSplits: List<SpeedrunRecordedSplit>
    ): List<SpeedrunSplit> {
        val byId = recordedSplits.associateBy { it.splitId }
        return splits.map { split ->
            val rec = byId[split.id] ?: return@map split
            val bestSeg = split.bestSegmentMs?.let { minOf(it, rec.segmentMs) } ?: rec.segmentMs
            split.copy(
                bestSegmentMs = bestSeg,
                pbSplitTimeMs = rec.cumulativeMs
            )
        }
    }

    fun applyBestSegmentsOnly(
        splits: List<SpeedrunSplit>,
        recordedSplits: List<SpeedrunRecordedSplit>
    ): List<SpeedrunSplit> {
        val byId = recordedSplits.associateBy { it.splitId }
        return splits.map { split ->
            val rec = byId[split.id] ?: return@map split
            val bestSeg = split.bestSegmentMs?.let { minOf(it, rec.segmentMs) } ?: rec.segmentMs
            split.copy(bestSegmentMs = bestSeg)
        }
    }
}

object GameCompanionCodec {
    private val moshi: Moshi = Moshi.Builder().build()
    private val checklistAdapter = moshi.adapter<List<CompanionChecklistItem>>(
        Types.newParameterizedType(List::class.java, CompanionChecklistItem::class.java)
    )
    private val splitsAdapter = moshi.adapter<List<SpeedrunSplit>>(
        Types.newParameterizedType(List::class.java, SpeedrunSplit::class.java)
    )

    fun toDomain(entity: GameCompanionProfileEntity): GameCompanionProfile {
        val widgets = entity.enabledWidgetsCsv
            .split(',')
            .mapNotNull { GameCompanionWidget.fromId(it) }
            .let { CompanionProfileRules.normalizeWidgets(it) }

        val checklist = runCatching {
            checklistAdapter.fromJson(entity.checklistJson).orEmpty()
        }.getOrDefault(emptyList())
            .filter { it.id.isNotBlank() || it.text.isNotBlank() }

        val pinnedRa = entity.pinnedAchievementIdsCsv
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()

        val pinnedApps = entity.pinnedAppPackagesCsv
            .split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        val splits = runCatching {
            splitsAdapter.fromJson(entity.speedrunSplitsJson).orEmpty()
        }.getOrDefault(emptyList())
            .filter { it.name.isNotBlank() }

        return GameCompanionProfile(
            gameId = entity.gameId,
            enabledWidgets = widgets,
            notesText = entity.notesText,
            checklist = checklist,
            pinnedAchievementIds = pinnedRa,
            pinnedAppPackages = pinnedApps,
            speedrunSplits = splits,
            speedrunPbMs = entity.speedrunPbMs,
            speedrunAttempts = entity.speedrunAttempts.coerceAtLeast(0),
            updatedAt = entity.updatedAt
        )
    }

    fun toEntity(profile: GameCompanionProfile): GameCompanionProfileEntity {
        val cleanWidgets = CompanionProfileRules.normalizeWidgets(profile.enabledWidgets)
        return GameCompanionProfileEntity(
            gameId = profile.gameId,
            enabledWidgetsCsv = cleanWidgets.joinToString(",") { it.id },
            notesText = profile.notesText,
            checklistJson = runCatching { checklistAdapter.toJson(profile.checklist) }.getOrDefault("[]"),
            pinnedAchievementIdsCsv = profile.pinnedAchievementIds.sorted().joinToString(","),
            pinnedAppPackagesCsv = profile.pinnedAppPackages.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(","),
            speedrunSplitsJson = runCatching { splitsAdapter.toJson(profile.speedrunSplits) }.getOrDefault("[]"),
            speedrunPbMs = profile.speedrunPbMs,
            speedrunAttempts = profile.speedrunAttempts.coerceAtLeast(0),
            updatedAt = if (profile.updatedAt > 0L) profile.updatedAt else System.currentTimeMillis()
        )
    }
}
