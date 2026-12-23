package com.example.feature.home

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.util.Locale
import java.util.UUID

enum class HomeWidgetCategory(val label: String) {
    GAMING("Gaming"),
    DAILY_INFO("Daily Info"),
    UTILITIES("Utilities")
}

enum class HomeWidgetSize(val id: String, val shortLabel: String, val label: String) {
    SMALL("SMALL", "S", "Small"),
    MEDIUM("MEDIUM", "M", "Medium"),
    WIDE("WIDE", "W", "Wide");

    fun next(): HomeWidgetSize = when (this) {
        SMALL -> MEDIUM
        MEDIUM -> WIDE
        WIDE -> SMALL
    }

    companion object {
        fun fromId(raw: String?): HomeWidgetSize =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

enum class HomeWidgetScreenTarget(val id: String, val shortLabel: String, val label: String) {
    MAIN("MAIN", "Main", "Main Screen"),
    COMPANION("COMPANION", "2nd", "Companion Screen"),
    AUTO("AUTO", "Auto", "Auto (2nd on Dual)");

    fun next(): HomeWidgetScreenTarget = when (this) {
        MAIN -> COMPANION
        COMPANION -> AUTO
        AUTO -> MAIN
    }

    companion object {
        fun fromId(raw: String?): HomeWidgetScreenTarget =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: AUTO
    }
}

enum class HomeWidgetType(
    val id: String,
    val title: String,
    val description: String,
    val category: HomeWidgetCategory,
    val defaultSize: HomeWidgetSize,
    val defaultTarget: HomeWidgetScreenTarget,
    val allowMultiple: Boolean = false
) {
    CLOCK_GREETING(
        id = "CLOCK_GREETING",
        title = "Clock & Greeting",
        description = "Bold live clock, date, and dynamic time-of-day greeting",
        category = HomeWidgetCategory.DAILY_INFO,
        defaultSize = HomeWidgetSize.MEDIUM,
        defaultTarget = HomeWidgetScreenTarget.MAIN
    ),
    WEATHER(
        id = "WEATHER",
        title = "Weather",
        description = "Live local weather, 12-hour hourly strip, and 4-day forecast",
        category = HomeWidgetCategory.DAILY_INFO,
        defaultSize = HomeWidgetSize.MEDIUM,
        defaultTarget = HomeWidgetScreenTarget.COMPANION
    ),
    CALENDAR(
        id = "CALENDAR",
        title = "Calendar & Reminders",
        description = "Mini month calendar, KoreDS reminders, and optional Android sync",
        category = HomeWidgetCategory.DAILY_INFO,
        defaultSize = HomeWidgetSize.WIDE,
        defaultTarget = HomeWidgetScreenTarget.COMPANION
    ),
    RECENT_GAMES(
        id = "RECENT_GAMES",
        title = "Recently Played",
        description = "Clean poster shelf with one-tap Resume Last Game pill",
        category = HomeWidgetCategory.GAMING,
        defaultSize = HomeWidgetSize.WIDE,
        defaultTarget = HomeWidgetScreenTarget.MAIN
    ),
    FAVORITE_GAMES(
        id = "FAVORITE_GAMES",
        title = "Favorite Games",
        description = "Your starred retro and Android games ready to launch",
        category = HomeWidgetCategory.GAMING,
        defaultSize = HomeWidgetSize.WIDE,
        defaultTarget = HomeWidgetScreenTarget.MAIN
    ),
    FAVORITE_APPS(
        id = "FAVORITE_APPS",
        title = "Favorite Apps",
        description = "Pinned Android apps with an in-widget Add App picker",
        category = HomeWidgetCategory.GAMING,
        defaultSize = HomeWidgetSize.WIDE,
        defaultTarget = HomeWidgetScreenTarget.MAIN
    ),
    DEVICE_VITALS(
        id = "DEVICE_VITALS",
        title = "Device Vitals",
        description = "Battery, thermal alerts, RAM, and ROM storage gauges",
        category = HomeWidgetCategory.UTILITIES,
        defaultSize = HomeWidgetSize.MEDIUM,
        defaultTarget = HomeWidgetScreenTarget.COMPANION
    ),
    RETRO_ACHIEVEMENTS(
        id = "RETRO_ACHIEVEMENTS",
        title = "RetroAchievements",
        description = "Trophy points, rank, and recent unlock progress",
        category = HomeWidgetCategory.GAMING,
        defaultSize = HomeWidgetSize.MEDIUM,
        defaultTarget = HomeWidgetScreenTarget.AUTO
    ),
    QUICK_ACTIONS(
        id = "QUICK_ACTIONS",
        title = "Quick Actions & Randomizer",
        description = "Surprise Me roller, Collections, Scan ROMs, and Search",
        category = HomeWidgetCategory.UTILITIES,
        defaultSize = HomeWidgetSize.MEDIUM,
        defaultTarget = HomeWidgetScreenTarget.MAIN
    ),
    PINNED_COLLECTION(
        id = "PINNED_COLLECTION",
        title = "Pinned Collection",
        description = "Feature any custom game collection directly on Home",
        category = HomeWidgetCategory.GAMING,
        defaultSize = HomeWidgetSize.WIDE,
        defaultTarget = HomeWidgetScreenTarget.MAIN,
        allowMultiple = true
    ),
    QUICK_NOTES(
        id = "QUICK_NOTES",
        title = "Quick Notes & Checklist",
        description = "Scratchpad note and tickable daily checklist with morning reset",
        category = HomeWidgetCategory.UTILITIES,
        defaultSize = HomeWidgetSize.MEDIUM,
        defaultTarget = HomeWidgetScreenTarget.AUTO
    );

    companion object {
        fun fromId(raw: String?): HomeWidgetType? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) }
    }
}

@Immutable
@JsonClass(generateAdapter = true)
data class HomeWidgetItem(
    val id: String = UUID.randomUUID().toString(),
    val typeId: String = HomeWidgetType.CLOCK_GREETING.id,
    val sizeId: String = HomeWidgetSize.MEDIUM.id,
    val targetId: String = HomeWidgetScreenTarget.MAIN.id,
    val collectionId: String? = null
) {
    val type: HomeWidgetType
        get() = HomeWidgetType.fromId(typeId) ?: HomeWidgetType.CLOCK_GREETING

    val size: HomeWidgetSize
        get() = HomeWidgetSize.fromId(sizeId)

    val target: HomeWidgetScreenTarget
        get() = HomeWidgetScreenTarget.fromId(targetId)
}

@Immutable
@JsonClass(generateAdapter = true)
data class HomeClockPrefs(
    val greetingName: String = "",
    val use24HourClock: Boolean = false
)

@Immutable
@JsonClass(generateAdapter = true)
data class WeatherHourlyEntry(
    val timeLabel: String = "",
    val tempValue: Double = 0.0,
    val weatherCode: Int = 0,
    val precipChance: Int = 0
)

@Immutable
@JsonClass(generateAdapter = true)
data class WeatherDailyEntry(
    val dayLabel: String = "",
    val weatherCode: Int = 0,
    val maxTemp: Double = 0.0,
    val minTemp: Double = 0.0
)

@Immutable
@JsonClass(generateAdapter = true)
data class WeatherForecastSnapshot(
    val cityName: String = "",
    val useFahrenheit: Boolean = true,
    val currentTemp: Double = 0.0,
    val feelsLikeTemp: Double = 0.0,
    val humidityPercent: Int = 0,
    val windSpeed: Double = 0.0,
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val todayHigh: Double = 0.0,
    val todayLow: Double = 0.0,
    val hourly: List<WeatherHourlyEntry> = emptyList(),
    val daily: List<WeatherDailyEntry> = emptyList(),
    val fetchedAtMs: Long = 0L
)

@Immutable
data class WeatherCityResult(
    val name: String,
    val admin1: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayLabel: String
        get() = listOf(name, admin1, country)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
}

@Immutable
@JsonClass(generateAdapter = true)
data class HomeWeatherPrefs(
    val cityName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** Null means auto-match device locale (US/LR/MM -> Fahrenheit, otherwise Celsius). */
    val useFahrenheitOverride: Boolean? = null,
    val cachedForecast: WeatherForecastSnapshot? = null
) {
    val isLocationConfigured: Boolean
        get() = latitude != null && longitude != null && cityName.isNotBlank()

    fun effectiveUseFahrenheit(locale: Locale = Locale.getDefault()): Boolean {
        useFahrenheitOverride?.let { return it }
        return locale.country.uppercase(Locale.US) in setOf("US", "LR", "MM", "BS", "BZ", "KY", "PW")
    }
}

@Immutable
@JsonClass(generateAdapter = true)
data class HomeCalendarReminder(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val dateIso: String = "", // yyyy-MM-dd
    val timeLabel: String = "",
    val isCompleted: Boolean = false
)

@Immutable
data class DeviceCalendarEvent(
    val id: Long,
    val title: String,
    val dateIso: String,
    val timeLabel: String,
    val isAllDay: Boolean
)

@Immutable
@JsonClass(generateAdapter = true)
data class HomeCalendarPrefs(
    val startWeekOnMonday: Boolean = false,
    val syncAndroidCalendar: Boolean = false,
    val reminders: List<HomeCalendarReminder> = emptyList()
)

@Immutable
@JsonClass(generateAdapter = true)
data class HomeChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val isDone: Boolean = false
)

@Immutable
@JsonClass(generateAdapter = true)
data class HomeNotesPrefs(
    val noteText: String = "",
    val checklist: List<HomeChecklistItem> = emptyList(),
    val autoResetDailyChecklist: Boolean = false,
    val lastResetDateIso: String = ""
)

@Immutable
@JsonClass(generateAdapter = true)
data class HomeHubConfig(
    val schemaVersion: Int = 1,
    val widgets: List<HomeWidgetItem> = HomeHubPreset.BALANCED_HUB.buildDefaultWidgets(),
    val useTransparentCards: Boolean = false,
    val clockPrefs: HomeClockPrefs = HomeClockPrefs(),
    val weatherPrefs: HomeWeatherPrefs = HomeWeatherPrefs(),
    val calendarPrefs: HomeCalendarPrefs = HomeCalendarPrefs(),
    val notesPrefs: HomeNotesPrefs = HomeNotesPrefs()
) {
    companion object {
        val DEFAULT: HomeHubConfig = HomeHubConfig()
        private val moshi: Moshi = Moshi.Builder().build()
        private val adapter = moshi.adapter(HomeHubConfig::class.java)

        fun toJson(config: HomeHubConfig): String = runCatching {
            adapter.toJson(config)
        }.getOrDefault("")

        fun fromJson(raw: String?): HomeHubConfig {
            if (raw.isNullOrBlank()) return DEFAULT
            return runCatching {
                val parsed = adapter.fromJson(raw) ?: return DEFAULT
                if (parsed.widgets.isEmpty()) parsed.copy(widgets = DEFAULT.widgets) else parsed
            }.getOrDefault(DEFAULT)
        }
    }
}

enum class HomeHubPreset(
    val id: String,
    val label: String,
    val subtitle: String
) {
    BALANCED_HUB(
        id = "BALANCED_HUB",
        label = "Balanced Hub",
        subtitle = "Gaming shelves on Main; Weather, Vitals, Calendar & Notes on Companion"
    ),
    PURE_GAMING(
        id = "PURE_GAMING",
        label = "Pure Gaming",
        subtitle = "Recent Games, Favorites, Favorite Apps, RetroAchievements & Randomizer"
    ),
    DAILY_INFO(
        id = "DAILY_INFO",
        label = "Info & Daily",
        subtitle = "Clock, Weather, Calendar & Reminders, Notes, and Device Vitals first"
    ),
    DUAL_SCREEN_COMMAND(
        id = "DUAL_SCREEN_COMMAND",
        label = "Dual-Screen Command",
        subtitle = "Maximizes both screens with games up top and full live dashboard below"
    ),
    MINIMAL(
        id = "MINIMAL",
        label = "Minimal",
        subtitle = "Ultra-clean Clock, Recently Played, Weather, and Quick Actions only"
    );

    fun buildDefaultWidgets(): List<HomeWidgetItem> = when (this) {
        BALANCED_HUB -> listOf(
            HomeWidgetItem("w_clock", HomeWidgetType.CLOCK_GREETING.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_actions", HomeWidgetType.QUICK_ACTIONS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_recent", HomeWidgetType.RECENT_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_favorites", HomeWidgetType.FAVORITE_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_apps", HomeWidgetType.FAVORITE_APPS.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_weather", HomeWidgetType.WEATHER.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_vitals", HomeWidgetType.DEVICE_VITALS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_calendar", HomeWidgetType.CALENDAR.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_ra", HomeWidgetType.RETRO_ACHIEVEMENTS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.AUTO.id),
            HomeWidgetItem("w_notes", HomeWidgetType.QUICK_NOTES.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.AUTO.id)
        )

        PURE_GAMING -> listOf(
            HomeWidgetItem("w_recent", HomeWidgetType.RECENT_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_favorites", HomeWidgetType.FAVORITE_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_apps", HomeWidgetType.FAVORITE_APPS.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_ra", HomeWidgetType.RETRO_ACHIEVEMENTS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_actions", HomeWidgetType.QUICK_ACTIONS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_vitals", HomeWidgetType.DEVICE_VITALS.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.COMPANION.id)
        )

        DAILY_INFO -> listOf(
            HomeWidgetItem("w_clock", HomeWidgetType.CLOCK_GREETING.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_weather", HomeWidgetType.WEATHER.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_calendar", HomeWidgetType.CALENDAR.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_notes", HomeWidgetType.QUICK_NOTES.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_vitals", HomeWidgetType.DEVICE_VITALS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_recent", HomeWidgetType.RECENT_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_apps", HomeWidgetType.FAVORITE_APPS.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.COMPANION.id)
        )

        DUAL_SCREEN_COMMAND -> listOf(
            HomeWidgetItem("w_recent", HomeWidgetType.RECENT_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_favorites", HomeWidgetType.FAVORITE_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_apps", HomeWidgetType.FAVORITE_APPS.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_clock", HomeWidgetType.CLOCK_GREETING.id, HomeWidgetSize.SMALL.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_weather", HomeWidgetType.WEATHER.id, HomeWidgetSize.SMALL.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_vitals", HomeWidgetType.DEVICE_VITALS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_actions", HomeWidgetType.QUICK_ACTIONS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_calendar", HomeWidgetType.CALENDAR.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_ra", HomeWidgetType.RETRO_ACHIEVEMENTS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w_notes", HomeWidgetType.QUICK_NOTES.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id)
        )

        MINIMAL -> listOf(
            HomeWidgetItem("w_clock", HomeWidgetType.CLOCK_GREETING.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_weather", HomeWidgetType.WEATHER.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.AUTO.id),
            HomeWidgetItem("w_recent", HomeWidgetType.RECENT_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("w_actions", HomeWidgetType.QUICK_ACTIONS.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.AUTO.id)
        )
    }

    fun applyPreservingUserData(current: HomeHubConfig): HomeHubConfig =
        current.copy(widgets = buildDefaultWidgets())
}

// ── Deterministic Bento Row Packing & Dual/Single-Screen Partitioning ──

@Immutable
data class HomeBentoSlot(
    val widget: HomeWidgetItem,
    val weight: Float
)

@Immutable
data class HomeBentoRow(
    val slots: List<HomeBentoSlot>
)

@Immutable
data class HomeScreenPartition(
    val mainWidgets: List<HomeWidgetItem>,
    val companionWidgets: List<HomeWidgetItem>,
    val foldedCompanionCount: Int = 0
)

object HomeBentoRowPacker {

    /**
     * Splits configured Home widgets across Main and Companion screens.
     * - When Dual Screen is active: MAIN goes to Main, COMPANION & AUTO go to Companion
     *   (if Main would be empty, promotes the first widget so Main is never blank).
     * - When Single Screen is active: MAIN comes first, followed seamlessly by COMPANION & AUTO
     *   in one unified vertical scroll.
     */
    fun partitionForDisplays(
        widgets: List<HomeWidgetItem>,
        isDualScreenActive: Boolean
    ): HomeScreenPartition {
        val mainExplicit = widgets.filter { it.target == HomeWidgetScreenTarget.MAIN }
        val companionPool = widgets.filter {
            it.target == HomeWidgetScreenTarget.COMPANION || it.target == HomeWidgetScreenTarget.AUTO
        }
        return if (isDualScreenActive) {
            if (mainExplicit.isNotEmpty()) {
                HomeScreenPartition(
                    mainWidgets = mainExplicit,
                    companionWidgets = companionPool,
                    foldedCompanionCount = 0
                )
            } else {
                // Guarantee Main Screen always has at least one card
                HomeScreenPartition(
                    mainWidgets = companionPool.take(1),
                    companionWidgets = companionPool.drop(1),
                    foldedCompanionCount = 0
                )
            }
        } else {
            HomeScreenPartition(
                mainWidgets = mainExplicit + companionPool,
                companionWidgets = emptyList(),
                foldedCompanionCount = companionPool.size
            )
        }
    }

    /**
     * Packs an ordered widget list into balanced Bento rows across [columnCount] columns (2 or 4).
     * - SMALL = 1 column
     * - MEDIUM = 1 column on 2-col narrow screens, 2 columns on 4-col wide screens
     * - WIDE = full row ([columnCount] columns)
     */
    fun packRows(
        widgets: List<HomeWidgetItem>,
        columnCount: Int
    ): List<HomeBentoRow> {
        val cols = columnCount.coerceAtLeast(1)
        if (widgets.isEmpty()) return emptyList()
        val rows = mutableListOf<HomeBentoRow>()
        val currentRow = mutableListOf<HomeBentoSlot>()
        var usedCols = 0

        fun flush() {
            if (currentRow.isNotEmpty()) {
                rows += HomeBentoRow(currentRow.toList())
                currentRow.clear()
                usedCols = 0
            }
        }

        for (widget in widgets) {
            val span = spanFor(widget.size, cols)
            if (span >= cols) {
                flush()
                rows += HomeBentoRow(listOf(HomeBentoSlot(widget, cols.toFloat())))
            } else {
                if (usedCols + span > cols) {
                    flush()
                }
                currentRow += HomeBentoSlot(widget, span.toFloat())
                usedCols += span
                if (usedCols >= cols) {
                    flush()
                }
            }
        }
        flush()
        return rows
    }

    fun spanFor(size: HomeWidgetSize, columnCount: Int): Int = when (size) {
        HomeWidgetSize.SMALL -> 1
        HomeWidgetSize.MEDIUM -> if (columnCount >= 4) 2 else 1
        HomeWidgetSize.WIDE -> columnCount.coerceAtLeast(1)
    }
}
