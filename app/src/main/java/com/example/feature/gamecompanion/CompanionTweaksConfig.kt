package com.example.feature.gamecompanion

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ScrapeLavender
import org.json.JSONArray
import org.json.JSONObject

/**
 * Widget categories shown as top switcher chips inside Settings -> Game Companion.
 */
enum class CompanionSettingsCategory(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    STUDIO("studio", "Studio & Presets", "Studio"),
    DECK_HOME("deck_home", "Deck & Home", "Home"),
    SPEEDRUN("speedrun", "Speedrun Timer", "Speedrun"),
    TROPHIES("trophies", "Trophies", "Trophies"),
    NOTES("notes", "Notes & Checklists", "Notes"),
    QUICK_APPS("quick_apps", "Quick Apps", "Apps"),
    GUIDES("guides", "Walkthrough Guides", "Guides"),
    VITALS("vitals", "System Vitals", "Vitals")
}

enum class CompanionAccentChoice(val id: String, val label: String, val fixedColor: Color?) {
    AUTO_CONSOLE("AUTO_CONSOLE", "Console Match", null),
    CYAN("CYAN", "Kore Cyan", KoreCyan),
    LAVENDER("LAVENDER", "Lavender", ScrapeLavender),
    EMERALD("EMERALD", "Emerald", CloudEmerald),
    GOLD("GOLD", "Hardcore Gold", HardcoreGold),
    CRIMSON("CRIMSON", "Crimson", AlertCrimson);

    fun resolve(consoleColor: Color): Color = fixedColor ?: consoleColor

    companion object {
        fun fromId(raw: String?): CompanionAccentChoice =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: AUTO_CONSOLE
    }
}

enum class CompanionBackgroundStyle(val id: String, val label: String) {
    AMOLED_BLACK("AMOLED_BLACK", "AMOLED Black"),
    OBSIDIAN("OBSIDIAN", "Obsidian"),
    BLURRED_ART("BLURRED_ART", "Soft Boxart");

    companion object {
        fun fromId(raw: String?): CompanionBackgroundStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: BLURRED_ART
    }
}

enum class CompanionDensity(val id: String, val label: String) {
    COMPACT("COMPACT", "Compact"),
    COMFORTABLE("COMFORTABLE", "Comfortable"),
    SPACIOUS("SPACIOUS", "Spacious");

    companion object {
        fun fromId(raw: String?): CompanionDensity =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: COMFORTABLE
    }
}

enum class CompanionBoxartStyle(val id: String, val label: String) {
    HERO("HERO", "Hero"),
    COMPACT("COMPACT", "Compact"),
    HIDDEN("HIDDEN", "Hidden");

    companion object {
        fun fromId(raw: String?): CompanionBoxartStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: COMPACT
    }
}

enum class CompanionSwipeMode(val id: String, val label: String) {
    TWO_FINGER_ONLY("TWO_FINGER_ONLY", "2-Finger Swipe"),
    TWO_FINGER_PLUS_EDGE("TWO_FINGER_PLUS_EDGE", "2-Finger + Edge");

    companion object {
        fun fromId(raw: String?): CompanionSwipeMode =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: TWO_FINGER_ONLY
    }
}

enum class CompanionOledDimStyle(val id: String, val label: String) {
    PITCH_BLACK("PITCH_BLACK", "Pitch Black"),
    FLOATING_CLOCK("FLOATING_CLOCK", "Floating Clock"),
    MINIMAL_TIMER_BATTERY("MINIMAL_TIMER_BATTERY", "Timer + Battery");

    companion object {
        fun fromId(raw: String?): CompanionOledDimStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: PITCH_BLACK
    }
}

enum class SpeedrunTimerFontSize(val id: String, val label: String, val spSize: Float) {
    COMPACT("COMPACT", "Compact", 24f),
    STANDARD("STANDARD", "Standard", 30f),
    JUMBO("JUMBO", "Jumbo", 38f);

    companion object {
        fun fromId(raw: String?): SpeedrunTimerFontSize =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD
    }
}

enum class SpeedrunComparisonTarget(val id: String, val label: String) {
    PERSONAL_BEST("PERSONAL_BEST", "Personal Best"),
    BEST_SEGMENTS("BEST_SEGMENTS", "Best Segments");

    companion object {
        fun fromId(raw: String?): SpeedrunComparisonTarget =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: PERSONAL_BEST
    }
}

enum class SpeedrunDeltaPalette(val id: String, val label: String) {
    CLASSIC("CLASSIC", "Classic (Green/Red/Gold)"),
    HIGH_CONTRAST("HIGH_CONTRAST", "High Contrast (Cyan/Amber/Gold)");

    companion object {
        fun fromId(raw: String?): SpeedrunDeltaPalette =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: CLASSIC
    }
}

enum class TrophySortOrder(val id: String, val label: String) {
    DEFAULT("DEFAULT", "Default"),
    POINTS_DESC("POINTS_DESC", "Points High → Low"),
    POINTS_ASC("POINTS_ASC", "Points Low → High"),
    UNLOCKED_FIRST("UNLOCKED_FIRST", "Unlocked First"),
    LOCKED_FIRST("LOCKED_FIRST", "Locked First");

    companion object {
        fun fromId(raw: String?): TrophySortOrder =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

enum class TrophyUnlockAlertStyle(val id: String, val label: String) {
    GOLD_BANNER_HAPTIC("GOLD_BANNER_HAPTIC", "Gold Banner + Haptic"),
    SUBTLE_GLOW("SUBTLE_GLOW", "Subtle Glow"),
    SILENT("SILENT", "Silent");

    companion object {
        fun fromId(raw: String?): TrophyUnlockAlertStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: GOLD_BANNER_HAPTIC
    }
}

enum class NotesFontSize(val id: String, val label: String, val spSize: Float) {
    SMALL("SMALL", "Small", 13f),
    MEDIUM("MEDIUM", "Medium", 15f),
    LARGE("LARGE", "Large", 18f);

    companion object {
        fun fromId(raw: String?): NotesFontSize =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

enum class NotesTimestampStyle(val id: String, val label: String) {
    SESSION("SESSION", "Session [12:34]"),
    CLOCK("CLOCK", "Clock [9:45 PM]"),
    BOTH("BOTH", "Both");

    companion object {
        fun fromId(raw: String?): NotesTimestampStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: SESSION
    }
}

enum class QuickAppsTileStyle(val id: String, val label: String) {
    ICON_AND_LABEL("ICON_AND_LABEL", "Icon + Label"),
    ICON_ONLY("ICON_ONLY", "Icon Only"),
    COMPACT_LIST("COMPACT_LIST", "Compact List");

    companion object {
        fun fromId(raw: String?): QuickAppsTileStyle =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: ICON_AND_LABEL
    }
}

enum class ReturnPillSide(val id: String, val label: String) {
    LEFT("LEFT", "Left Edge"),
    RIGHT("RIGHT", "Right Edge");

    companion object {
        fun fromId(raw: String?): ReturnPillSide =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: RIGHT
    }
}

enum class ReturnPillSize(val id: String, val label: String) {
    MINI("MINI", "Mini"),
    STANDARD("STANDARD", "Standard");

    companion object {
        fun fromId(raw: String?): ReturnPillSize =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: STANDARD
    }
}

// ── Per-Widget Deep Tweaks Models ──

@Immutable
data class DeckHomeTweaks(
    val accentChoice: CompanionAccentChoice = CompanionAccentChoice.AUTO_CONSOLE,
    val backgroundStyle: CompanionBackgroundStyle = CompanionBackgroundStyle.BLURRED_ART,
    val density: CompanionDensity = CompanionDensity.COMFORTABLE,
    val boxartStyle: CompanionBoxartStyle = CompanionBoxartStyle.COMPACT,
    val showSessionClockTile: Boolean = true,
    val showPlaytimeTile: Boolean = true,
    val showTrophiesTile: Boolean = true,
    val showPersonalBestTile: Boolean = true,
    val showNotesCountTile: Boolean = true,
    val sessionGoalMinutes: Int = 0, // 0 = Off, or 15/30/45/60/90/120
    val bannerDurationSec: Int = 2, // 0 = Off, 1..5
    val swipeMode: CompanionSwipeMode = CompanionSwipeMode.TWO_FINGER_ONLY,
    val swipeHapticsEnabled: Boolean = true,
    val oledDimStyle: CompanionOledDimStyle = CompanionOledDimStyle.PITCH_BLACK
)

@Immutable
data class SpeedrunTweaks(
    val simpleMode: Boolean = false,
    val showCentiseconds: Boolean = true,
    val splitHaptics: Boolean = true,
    val timerFontSize: SpeedrunTimerFontSize = SpeedrunTimerFontSize.STANDARD,
    val showSumOfBestFooter: Boolean = true,
    val comparisonTarget: SpeedrunComparisonTarget = SpeedrunComparisonTarget.PERSONAL_BEST,
    val deltaPalette: SpeedrunDeltaPalette = SpeedrunDeltaPalette.CLASSIC,
    val showAttemptsAndCategory: Boolean = true
)

@Immutable
data class TrophiesTweaks(
    val refreshIntervalSec: Int = 0, // 0 = Manual, 30, 60, 120
    val sortOrder: TrophySortOrder = TrophySortOrder.DEFAULT,
    val spoilerBlurLocked: Boolean = false,
    val unlockAlertStyle: TrophyUnlockAlertStyle = TrophyUnlockAlertStyle.GOLD_BANNER_HAPTIC,
    val compactCards: Boolean = false,
    val showPointsBadges: Boolean = true,
    val showProgressBar: Boolean = true
)

@Immutable
data class NotesTweaks(
    val fontSize: NotesFontSize = NotesFontSize.MEDIUM,
    val useMonospaceFont: Boolean = false,
    val timestampStyle: NotesTimestampStyle = NotesTimestampStyle.SESSION,
    val customQuickTags: List<String> = CompanionProfileRules.QUICK_NOTE_TAGS,
    val showChecklistProgress: Boolean = true,
    val hideCompletedChecklistItems: Boolean = false
)

@Immutable
data class QuickAppsTweaks(
    val gridColumns: Int = 3, // 2, 3, or 4
    val tileStyle: QuickAppsTileStyle = QuickAppsTileStyle.ICON_AND_LABEL,
    val showRecentStrip: Boolean = true,
    val returnPillSide: ReturnPillSide = ReturnPillSide.RIGHT,
    val returnPillSize: ReturnPillSize = ReturnPillSize.STANDARD,
    val returnPillOpacity: Float = 0.90f, // 0.30f..1.0f
    val returnPillAutoFade: Boolean = false
)

@Immutable
data class GuidesTweaks(
    val defaultEngineId: String = WalkthroughSearchEngine.GOOGLE.id,
    val autoAppendConsoleName: Boolean = true,
    val customQuickChips: List<String> = CompanionProfileRules.WALKTHROUGH_QUICK_CHIPS,
    val saveSearchHistory: Boolean = true,
    val openOnSecondScreen: Boolean = true
)

@Immutable
data class VitalsTweaks(
    val useFahrenheit: Boolean = false,
    val pollIntervalSec: Int = 2, // 1, 2, 5
    val showSparklines: Boolean = true,
    val thermalWarningCelsius: Int = 42, // 35..50
    val lowBatteryWarningPercent: Int = 20, // 10..35
    val showSessionTile: Boolean = true,
    val showPlaytimeTile: Boolean = true,
    val showBatteryTile: Boolean = true,
    val showThermalTile: Boolean = true,
    val showRamTile: Boolean = true,
    val showStorageTile: Boolean = true
)

/**
 * Complete unified Game Companion tweaks configuration (used globally in DataStore
 * and optionally overridden per game inside GameCompanionProfile).
 */
@Immutable
data class CompanionTweaksConfig(
    val deck: DeckHomeTweaks = DeckHomeTweaks(),
    val speedrun: SpeedrunTweaks = SpeedrunTweaks(),
    val trophies: TrophiesTweaks = TrophiesTweaks(),
    val notes: NotesTweaks = NotesTweaks(),
    val quickApps: QuickAppsTweaks = QuickAppsTweaks(),
    val guides: GuidesTweaks = GuidesTweaks(),
    val vitals: VitalsTweaks = VitalsTweaks()
) {
    fun resetCategory(category: CompanionSettingsCategory): CompanionTweaksConfig = when (category) {
        CompanionSettingsCategory.STUDIO -> DEFAULT
        CompanionSettingsCategory.DECK_HOME -> copy(deck = DeckHomeTweaks())
        CompanionSettingsCategory.SPEEDRUN -> copy(speedrun = SpeedrunTweaks())
        CompanionSettingsCategory.TROPHIES -> copy(trophies = TrophiesTweaks())
        CompanionSettingsCategory.NOTES -> copy(notes = NotesTweaks())
        CompanionSettingsCategory.QUICK_APPS -> copy(quickApps = QuickAppsTweaks())
        CompanionSettingsCategory.GUIDES -> copy(guides = GuidesTweaks())
        CompanionSettingsCategory.VITALS -> copy(vitals = VitalsTweaks())
    }

    fun toJson(): String = toJsonObject().toString()

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("deck", JSONObject().apply {
            put("accentChoice", deck.accentChoice.id)
            put("backgroundStyle", deck.backgroundStyle.id)
            put("density", deck.density.id)
            put("boxartStyle", deck.boxartStyle.id)
            put("showSessionClockTile", deck.showSessionClockTile)
            put("showPlaytimeTile", deck.showPlaytimeTile)
            put("showTrophiesTile", deck.showTrophiesTile)
            put("showPersonalBestTile", deck.showPersonalBestTile)
            put("showNotesCountTile", deck.showNotesCountTile)
            put("sessionGoalMinutes", deck.sessionGoalMinutes)
            put("bannerDurationSec", deck.bannerDurationSec)
            put("swipeMode", deck.swipeMode.id)
            put("swipeHapticsEnabled", deck.swipeHapticsEnabled)
            put("oledDimStyle", deck.oledDimStyle.id)
        })
        put("speedrun", JSONObject().apply {
            put("simpleMode", speedrun.simpleMode)
            put("showCentiseconds", speedrun.showCentiseconds)
            put("splitHaptics", speedrun.splitHaptics)
            put("timerFontSize", speedrun.timerFontSize.id)
            put("showSumOfBestFooter", speedrun.showSumOfBestFooter)
            put("comparisonTarget", speedrun.comparisonTarget.id)
            put("deltaPalette", speedrun.deltaPalette.id)
            put("showAttemptsAndCategory", speedrun.showAttemptsAndCategory)
        })
        put("trophies", JSONObject().apply {
            put("refreshIntervalSec", trophies.refreshIntervalSec)
            put("sortOrder", trophies.sortOrder.id)
            put("spoilerBlurLocked", trophies.spoilerBlurLocked)
            put("unlockAlertStyle", trophies.unlockAlertStyle.id)
            put("compactCards", trophies.compactCards)
            put("showPointsBadges", trophies.showPointsBadges)
            put("showProgressBar", trophies.showProgressBar)
        })
        put("notes", JSONObject().apply {
            put("fontSize", notes.fontSize.id)
            put("useMonospaceFont", notes.useMonospaceFont)
            put("timestampStyle", notes.timestampStyle.id)
            put("customQuickTags", JSONArray(notes.customQuickTags))
            put("showChecklistProgress", notes.showChecklistProgress)
            put("hideCompletedChecklistItems", notes.hideCompletedChecklistItems)
        })
        put("quickApps", JSONObject().apply {
            put("gridColumns", quickApps.gridColumns)
            put("tileStyle", quickApps.tileStyle.id)
            put("showRecentStrip", quickApps.showRecentStrip)
            put("returnPillSide", quickApps.returnPillSide.id)
            put("returnPillSize", quickApps.returnPillSize.id)
            put("returnPillOpacity", quickApps.returnPillOpacity.toDouble())
            put("returnPillAutoFade", quickApps.returnPillAutoFade)
        })
        put("guides", JSONObject().apply {
            put("defaultEngineId", guides.defaultEngineId)
            put("autoAppendConsoleName", guides.autoAppendConsoleName)
            put("customQuickChips", JSONArray(guides.customQuickChips))
            put("saveSearchHistory", guides.saveSearchHistory)
            put("openOnSecondScreen", guides.openOnSecondScreen)
        })
        put("vitals", JSONObject().apply {
            put("useFahrenheit", vitals.useFahrenheit)
            put("pollIntervalSec", vitals.pollIntervalSec)
            put("showSparklines", vitals.showSparklines)
            put("thermalWarningCelsius", vitals.thermalWarningCelsius)
            put("lowBatteryWarningPercent", vitals.lowBatteryWarningPercent)
            put("showSessionTile", vitals.showSessionTile)
            put("showPlaytimeTile", vitals.showPlaytimeTile)
            put("showBatteryTile", vitals.showBatteryTile)
            put("showThermalTile", vitals.showThermalTile)
            put("showRamTile", vitals.showRamTile)
            put("showStorageTile", vitals.showStorageTile)
        })
    }

    companion object {
        val DEFAULT = CompanionTweaksConfig()

        fun fromJson(raw: String?): CompanionTweaksConfig {
            if (raw.isNullOrBlank()) return DEFAULT
            return runCatching { fromJsonObject(JSONObject(raw)) }.getOrDefault(DEFAULT)
        }

        fun fromJsonObject(root: JSONObject): CompanionTweaksConfig {
            val d = root.optJSONObject("deck")
            val s = root.optJSONObject("speedrun")
            val t = root.optJSONObject("trophies")
            val n = root.optJSONObject("notes")
            val q = root.optJSONObject("quickApps")
            val g = root.optJSONObject("guides")
            val v = root.optJSONObject("vitals")

            return CompanionTweaksConfig(
                deck = if (d != null) DeckHomeTweaks(
                    accentChoice = CompanionAccentChoice.fromId(d.optString("accentChoice")),
                    backgroundStyle = CompanionBackgroundStyle.fromId(d.optString("backgroundStyle")),
                    density = CompanionDensity.fromId(d.optString("density")),
                    boxartStyle = CompanionBoxartStyle.fromId(d.optString("boxartStyle")),
                    showSessionClockTile = d.optBoolean("showSessionClockTile", true),
                    showPlaytimeTile = d.optBoolean("showPlaytimeTile", true),
                    showTrophiesTile = d.optBoolean("showTrophiesTile", true),
                    showPersonalBestTile = d.optBoolean("showPersonalBestTile", true),
                    showNotesCountTile = d.optBoolean("showNotesCountTile", true),
                    sessionGoalMinutes = d.optInt("sessionGoalMinutes", 0).coerceIn(0, 240),
                    bannerDurationSec = d.optInt("bannerDurationSec", 2).coerceIn(0, 5),
                    swipeMode = CompanionSwipeMode.fromId(d.optString("swipeMode")),
                    swipeHapticsEnabled = d.optBoolean("swipeHapticsEnabled", true),
                    oledDimStyle = CompanionOledDimStyle.fromId(d.optString("oledDimStyle"))
                ) else DeckHomeTweaks(),
                speedrun = if (s != null) SpeedrunTweaks(
                    simpleMode = s.optBoolean("simpleMode", false),
                    showCentiseconds = s.optBoolean("showCentiseconds", true),
                    splitHaptics = s.optBoolean("splitHaptics", true),
                    timerFontSize = SpeedrunTimerFontSize.fromId(s.optString("timerFontSize")),
                    showSumOfBestFooter = s.optBoolean("showSumOfBestFooter", true),
                    comparisonTarget = SpeedrunComparisonTarget.fromId(s.optString("comparisonTarget")),
                    deltaPalette = SpeedrunDeltaPalette.fromId(s.optString("deltaPalette")),
                    showAttemptsAndCategory = s.optBoolean("showAttemptsAndCategory", true)
                ) else SpeedrunTweaks(),
                trophies = if (t != null) TrophiesTweaks(
                    refreshIntervalSec = t.optInt("refreshIntervalSec", 0).let {
                        if (it in setOf(0, 30, 60, 120)) it else 0
                    },
                    sortOrder = TrophySortOrder.fromId(t.optString("sortOrder")),
                    spoilerBlurLocked = t.optBoolean("spoilerBlurLocked", false),
                    unlockAlertStyle = TrophyUnlockAlertStyle.fromId(t.optString("unlockAlertStyle")),
                    compactCards = t.optBoolean("compactCards", false),
                    showPointsBadges = t.optBoolean("showPointsBadges", true),
                    showProgressBar = t.optBoolean("showProgressBar", true)
                ) else TrophiesTweaks(),
                notes = if (n != null) NotesTweaks(
                    fontSize = NotesFontSize.fromId(n.optString("fontSize")),
                    useMonospaceFont = n.optBoolean("useMonospaceFont", false),
                    timestampStyle = NotesTimestampStyle.fromId(n.optString("timestampStyle")),
                    customQuickTags = readStringList(n.optJSONArray("customQuickTags"))
                        .ifEmpty { CompanionProfileRules.QUICK_NOTE_TAGS },
                    showChecklistProgress = n.optBoolean("showChecklistProgress", true),
                    hideCompletedChecklistItems = n.optBoolean("hideCompletedChecklistItems", false)
                ) else NotesTweaks(),
                quickApps = if (q != null) QuickAppsTweaks(
                    gridColumns = q.optInt("gridColumns", 3).coerceIn(2, 4),
                    tileStyle = QuickAppsTileStyle.fromId(q.optString("tileStyle")),
                    showRecentStrip = q.optBoolean("showRecentStrip", true),
                    returnPillSide = ReturnPillSide.fromId(q.optString("returnPillSide")),
                    returnPillSize = ReturnPillSize.fromId(q.optString("returnPillSize")),
                    returnPillOpacity = q.optDouble("returnPillOpacity", 0.90).toFloat().coerceIn(0.30f, 1.0f),
                    returnPillAutoFade = q.optBoolean("returnPillAutoFade", false)
                ) else QuickAppsTweaks(),
                guides = if (g != null) GuidesTweaks(
                    defaultEngineId = WalkthroughSearchEngine.fromId(g.optString("defaultEngineId")).id,
                    autoAppendConsoleName = g.optBoolean("autoAppendConsoleName", true),
                    customQuickChips = readStringList(g.optJSONArray("customQuickChips"))
                        .ifEmpty { CompanionProfileRules.WALKTHROUGH_QUICK_CHIPS },
                    saveSearchHistory = g.optBoolean("saveSearchHistory", true),
                    openOnSecondScreen = g.optBoolean("openOnSecondScreen", true)
                ) else GuidesTweaks(),
                vitals = if (v != null) VitalsTweaks(
                    useFahrenheit = v.optBoolean("useFahrenheit", false),
                    pollIntervalSec = v.optInt("pollIntervalSec", 2).let {
                        if (it in setOf(1, 2, 5)) it else 2
                    },
                    showSparklines = v.optBoolean("showSparklines", true),
                    thermalWarningCelsius = v.optInt("thermalWarningCelsius", 42).coerceIn(35, 50),
                    lowBatteryWarningPercent = v.optInt("lowBatteryWarningPercent", 20).coerceIn(10, 35),
                    showSessionTile = v.optBoolean("showSessionTile", true),
                    showPlaytimeTile = v.optBoolean("showPlaytimeTile", true),
                    showBatteryTile = v.optBoolean("showBatteryTile", true),
                    showThermalTile = v.optBoolean("showThermalTile", true),
                    showRamTile = v.optBoolean("showRamTile", true),
                    showStorageTile = v.optBoolean("showStorageTile", true)
                ) else VitalsTweaks()
            )
        }

        private fun readStringList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i, "").trim()
                    if (item.isNotBlank()) add(item)
                }
            }.distinct()
        }
    }
}

/**
 * 4 One-Tap Playstyle Presets for Settings -> Game Companion Studio.
 */
enum class CompanionPlaystylePreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val recommendedTabs: List<GameCompanionWidget>
) {
    SPEEDRUNNER(
        id = "SPEEDRUNNER",
        label = "Speedrunner",
        subtitle = "Jumbo timer, Sum of Best, 1s vitals & sharp Cyan accent",
        recommendedTabs = listOf(GameCompanionWidget.SPEEDRUN, GameCompanionWidget.VITALS, GameCompanionWidget.NOTES)
    ),
    TROPHY_HUNTER(
        id = "TROPHY_HUNTER",
        label = "Trophy Hunter",
        subtitle = "30s RA refresh, Gold alerts, spoiler shield & Guides",
        recommendedTabs = listOf(GameCompanionWidget.TROPHIES, GameCompanionWidget.WALKTHROUGH, GameCompanionWidget.NOTES)
    ),
    RPG_EXPLORER(
        id = "RPG_EXPLORER",
        label = "RPG Explorer",
        subtitle = "Large notes, auto-console guides, checklists & Quick Apps",
        recommendedTabs = listOf(GameCompanionWidget.NOTES, GameCompanionWidget.WALKTHROUGH, GameCompanionWidget.QUICK_APPS)
    ),
    MINIMAL_OLED(
        id = "MINIMAL_OLED",
        label = "Minimal OLED",
        subtitle = "Pure AMOLED black, floating clock dim & clean compact layout",
        recommendedTabs = listOf(GameCompanionWidget.VITALS, GameCompanionWidget.SPEEDRUN)
    );

    fun applyTo(base: CompanionTweaksConfig): CompanionTweaksConfig = when (this) {
        SPEEDRUNNER -> base.copy(
            deck = base.deck.copy(
                accentChoice = CompanionAccentChoice.CYAN,
                backgroundStyle = CompanionBackgroundStyle.AMOLED_BLACK,
                density = CompanionDensity.COMPACT,
                bannerDurationSec = 1
            ),
            speedrun = base.speedrun.copy(
                simpleMode = false,
                showCentiseconds = true,
                splitHaptics = true,
                timerFontSize = SpeedrunTimerFontSize.JUMBO,
                showSumOfBestFooter = true,
                showAttemptsAndCategory = true
            ),
            vitals = base.vitals.copy(pollIntervalSec = 1, showSparklines = true)
        )

        TROPHY_HUNTER -> base.copy(
            deck = base.deck.copy(
                accentChoice = CompanionAccentChoice.GOLD,
                backgroundStyle = CompanionBackgroundStyle.OBSIDIAN,
                density = CompanionDensity.COMFORTABLE,
                showTrophiesTile = true
            ),
            trophies = base.trophies.copy(
                refreshIntervalSec = 30,
                sortOrder = TrophySortOrder.POINTS_DESC,
                spoilerBlurLocked = true,
                unlockAlertStyle = TrophyUnlockAlertStyle.GOLD_BANNER_HAPTIC,
                showPointsBadges = true,
                showProgressBar = true
            ),
            guides = base.guides.copy(autoAppendConsoleName = true)
        )

        RPG_EXPLORER -> base.copy(
            deck = base.deck.copy(
                accentChoice = CompanionAccentChoice.EMERALD,
                backgroundStyle = CompanionBackgroundStyle.BLURRED_ART,
                boxartStyle = CompanionBoxartStyle.HERO,
                density = CompanionDensity.SPACIOUS
            ),
            notes = base.notes.copy(
                fontSize = NotesFontSize.LARGE,
                showChecklistProgress = true,
                hideCompletedChecklistItems = false
            ),
            guides = base.guides.copy(
                defaultEngineId = WalkthroughSearchEngine.STRATEGYWIKI.id,
                autoAppendConsoleName = true,
                saveSearchHistory = true
            ),
            quickApps = base.quickApps.copy(gridColumns = 3, tileStyle = QuickAppsTileStyle.ICON_AND_LABEL)
        )

        MINIMAL_OLED -> base.copy(
            deck = base.deck.copy(
                accentChoice = CompanionAccentChoice.AUTO_CONSOLE,
                backgroundStyle = CompanionBackgroundStyle.AMOLED_BLACK,
                density = CompanionDensity.COMPACT,
                boxartStyle = CompanionBoxartStyle.HIDDEN,
                bannerDurationSec = 1,
                oledDimStyle = CompanionOledDimStyle.FLOATING_CLOCK
            ),
            speedrun = base.speedrun.copy(
                simpleMode = true,
                showCentiseconds = false
            ),
            vitals = base.vitals.copy(
                pollIntervalSec = 5,
                showSparklines = false
            )
        )
    }
}

/**
 * Resolves effective Companion tweaks for any game: uses the game's optional override when active,
 * falling back seamlessly to global companion tweaks.
 */
object CompanionTweaksResolver {
    fun effectiveFor(
        globalTweaks: CompanionTweaksConfig,
        profile: GameCompanionProfile?
    ): CompanionTweaksConfig = profile?.tweaksOverride ?: globalTweaks
}
