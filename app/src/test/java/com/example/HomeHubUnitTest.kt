package com.example

import com.example.core.storage.FullBackupCodec
import com.example.data.local.FaceButtonLayout
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.feature.home.HomeBentoRowPacker
import com.example.feature.home.HomeCalendarPrefs
import com.example.feature.home.HomeCalendarReminder
import com.example.feature.home.HomeCalendarService
import com.example.feature.home.HomeChecklistItem
import com.example.feature.home.HomeClockPrefs
import com.example.feature.home.HomeHubConfig
import com.example.feature.home.HomeHubPreset
import com.example.feature.home.HomeHubViewModel
import com.example.feature.home.HomeNotesPrefs
import com.example.feature.home.HomeWeatherPrefs
import com.example.feature.home.HomeWeatherService
import com.example.feature.home.HomeWidgetItem
import com.example.feature.home.HomeWidgetScreenTarget
import com.example.feature.home.HomeWidgetSize
import com.example.feature.home.HomeWidgetType
import com.example.feature.home.WeatherConditionCategory
import com.example.feature.home.WeatherForecastSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HomeHubUnitTest {

    @Test
    fun bentoRowPacker_packsTwoAndFourColumnsCleanly() {
        val widgets = listOf(
            HomeWidgetItem("a", HomeWidgetType.CLOCK_GREETING.id, HomeWidgetSize.SMALL.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("b", HomeWidgetType.WEATHER.id, HomeWidgetSize.SMALL.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("c", HomeWidgetType.DEVICE_VITALS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.MAIN.id),
            HomeWidgetItem("d", HomeWidgetType.RECENT_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id)
        )

        val twoCol = HomeBentoRowPacker.packRows(widgets, columnCount = 2)
        // Row 0: a(1)+b(1), Row 1: c(1), Row 2: d(2)
        assertEquals(3, twoCol.size)
        assertEquals(listOf("a", "b"), twoCol[0].slots.map { it.widget.id })
        assertEquals(listOf("c"), twoCol[1].slots.map { it.widget.id })
        assertEquals(listOf("d"), twoCol[2].slots.map { it.widget.id })

        val fourCol = HomeBentoRowPacker.packRows(widgets, columnCount = 4)
        // Row 0: a(1)+b(1)+c(2) = 4, Row 1: d(4)
        assertEquals(2, fourCol.size)
        assertEquals(listOf("a", "b", "c"), fourCol[0].slots.map { it.widget.id })
        assertEquals(listOf("d"), fourCol[1].slots.map { it.widget.id })
    }

    @Test
    fun partitionForDisplays_splitsOnDualScreenAndFoldsOnSingleScreen() {
        val widgets = HomeHubPreset.BALANCED_HUB.buildDefaultWidgets()

        val dual = HomeBentoRowPacker.partitionForDisplays(widgets, isDualScreenActive = true)
        assertTrue(dual.mainWidgets.all { it.target == HomeWidgetScreenTarget.MAIN })
        assertTrue(dual.companionWidgets.all { it.target != HomeWidgetScreenTarget.MAIN })
        assertEquals(widgets.size, dual.mainWidgets.size + dual.companionWidgets.size)
        assertEquals(0, dual.foldedCompanionCount)

        val single = HomeBentoRowPacker.partitionForDisplays(widgets, isDualScreenActive = false)
        assertEquals(widgets.size, single.mainWidgets.size)
        assertTrue(single.companionWidgets.isEmpty())
        assertEquals(dual.companionWidgets.size, single.foldedCompanionCount)
        // Main widgets remain ordered ahead of folded Companion/Auto widgets
        assertEquals(dual.mainWidgets.map { it.id }, single.mainWidgets.take(dual.mainWidgets.size).map { it.id })
    }

    @Test
    fun partitionForDisplays_neverLeavesMainBlankEvenIfAllAssignedToCompanion() {
        val allCompanion = listOf(
            HomeWidgetItem("w1", HomeWidgetType.WEATHER.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
            HomeWidgetItem("w2", HomeWidgetType.DEVICE_VITALS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id)
        )
        val dual = HomeBentoRowPacker.partitionForDisplays(allCompanion, isDualScreenActive = true)
        assertEquals(listOf("w1"), dual.mainWidgets.map { it.id })
        assertEquals(listOf("w2"), dual.companionWidgets.map { it.id })
    }

    @Test
    fun homeHubConfig_moshiJsonRoundTripAndPresetPreservesUserData() {
        val original = HomeHubConfig(
            widgets = HomeHubPreset.DUAL_SCREEN_COMMAND.buildDefaultWidgets(),
            useTransparentCards = true,
            clockPrefs = HomeClockPrefs(greetingName = "Kevin", use24HourClock = true),
            weatherPrefs = HomeWeatherPrefs(
                cityName = "Seattle, Washington, United States",
                latitude = 47.6062,
                longitude = -122.3321,
                useFahrenheitOverride = true
            ),
            calendarPrefs = HomeCalendarPrefs(
                startWeekOnMonday = true,
                syncAndroidCalendar = false,
                reminders = listOf(
                    HomeCalendarReminder("r1", "Metroid race", "2026-12-24", "8:00 PM", false),
                    HomeCalendarReminder("r2", "Backup saves", "2026-12-22", "", true)
                )
            ),
            notesPrefs = HomeNotesPrefs(
                noteText = "Beat Water Temple",
                checklist = listOf(HomeChecklistItem("c1", "Charge Thor", true)),
                autoResetDailyChecklist = true,
                lastResetDateIso = "2026-12-22"
            )
        )

        val encoded = HomeHubConfig.toJson(original)
        val decoded = HomeHubConfig.fromJson(encoded)
        assertEquals(original, decoded)

        // Applying Minimal preset swaps widgets while keeping weather city, reminders, and notes
        val minimal = HomeHubPreset.MINIMAL.applyPreservingUserData(decoded)
        assertEquals(4, minimal.widgets.size)
        assertEquals("Seattle, Washington, United States", minimal.weatherPrefs.cityName)
        assertEquals(2, minimal.calendarPrefs.reminders.size)
        assertEquals("Beat Water Temple", minimal.notesPrefs.noteText)
    }

    @Test
    fun fullBackupCodec_preservesHomeHubConfigJson() {
        val hubConfig = HomeHubConfig(
            useTransparentCards = true,
            weatherPrefs = HomeWeatherPrefs(cityName = "Tokyo", latitude = 35.68, longitude = 139.69),
            notesPrefs = HomeNotesPrefs(noteText = "Practice Mario 64 16-star")
        )
        val hubJson = HomeHubConfig.toJson(hubConfig)
        val settings = UserSettings(
            rootRomsPath = "/storage/emulated/0/KoreDS/ROMs",
            buttonLayout = FaceButtonLayout.NINTENDO,
            focusHapticsEnabled = true,
            rommBaseUrl = "",
            rommAuthMode = RommAuthMode.OAUTH,
            rommUsername = "",
            rommAccessToken = "",
            rommApiToken = "",
            raUsername = "",
            raApiKey = "",
            homeHubConfigJson = hubJson
        )

        val rawBackup = FullBackupCodec.serialize(
            settings = settings,
            consoleOverrides = emptyList(),
            games = emptyList(),
            collections = emptyList(),
            collectionRefs = emptyList()
        )
        val restored = FullBackupCodec.deserialize(rawBackup)
        assertEquals(hubJson, restored.settings.homeHubConfigJson)

        val parsedHub = HomeHubConfig.fromJson(restored.settings.homeHubConfigJson)
        assertEquals("Tokyo", parsedHub.weatherPrefs.cityName)
        assertTrue(parsedHub.useTransparentCards)
        assertEquals("Practice Mario 64 16-star", parsedHub.notesPrefs.noteText)
    }

    @Test
    fun weatherService_parsesOpenMeteoGeocodingAndForecastAndUnits() {
        val geoJson = """
            {
              "results": [
                {"name": "Seattle", "admin1": "Washington", "country": "United States", "latitude": 47.6062, "longitude": -122.3321}
              ]
            }
        """.trimIndent()
        val cities = HomeWeatherService.parseGeocodingJson(geoJson)
        assertEquals(1, cities.size)
        assertEquals("Seattle, Washington, United States", cities.first().displayLabel)

        val forecastJson = """
            {
              "current": {
                "temperature_2m": 54.2,
                "apparent_temperature": 51.0,
                "relative_humidity_2m": 78,
                "weather_code": 61,
                "wind_speed_10m": 8.4,
                "is_day": 1
              },
              "hourly": {
                "time": ["2026-12-22T14:00", "2026-12-22T15:00"],
                "temperature_2m": [54.0, 53.1],
                "weather_code": [61, 3],
                "precipitation_probability": [65, 20]
              },
              "daily": {
                "time": ["2026-12-22", "2026-12-23", "2026-12-24", "2026-12-25"],
                "weather_code": [61, 2, 0, 71],
                "temperature_2m_max": [55.0, 50.0, 48.0, 36.0],
                "temperature_2m_min": [42.0, 39.0, 35.0, 28.0]
              }
            }
        """.trimIndent()

        val snap = HomeWeatherService.parseForecastJson(
            rawJson = forecastJson,
            cityName = "Seattle",
            useFahrenheit = true,
            nowMs = 1_000_000L
        )
        assertNotNull(snap)
        snap!!
        assertEquals(54.2, snap.currentTemp, 0.01)
        assertEquals(78, snap.humidityPercent)
        assertEquals(WeatherConditionCategory.RAIN, HomeWeatherService.wmoCategory(snap.weatherCode))
        assertEquals(2, snap.hourly.size)
        assertEquals("2 PM", snap.hourly[0].timeLabel)
        assertEquals(4, snap.daily.size)
        assertEquals("Today", snap.daily[0].dayLabel)
        assertEquals(55.0, snap.todayHigh, 0.01)
        assertEquals(42.0, snap.todayLow, 0.01)

        // 30-minute staleness threshold
        assertFalse(HomeWeatherService.isForecastStale(snap, nowMs = 1_000_000L + 29L * 60_000L))
        assertTrue(HomeWeatherService.isForecastStale(snap, nowMs = 1_000_000L + 30L * 60_000L))

        // Locale auto-match + manual override
        val autoPrefs = HomeWeatherPrefs()
        assertTrue(autoPrefs.effectiveUseFahrenheit(Locale.US))
        assertFalse(autoPrefs.effectiveUseFahrenheit(Locale.JAPAN))
        assertTrue(autoPrefs.copy(useFahrenheitOverride = true).effectiveUseFahrenheit(Locale.JAPAN))
    }

    @Test
    fun calendarService_buildsSundayAndMondayMonthGridsCorrectly() {
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), HomeCalendarService.weekdayHeaders(false))
        assertEquals(listOf("M", "T", "W", "T", "F", "S", "S"), HomeCalendarService.weekdayHeaders(true))

        // December 2026 starts on Tuesday (Dec 1, 2026 = Tuesday)
        val sundayStart = HomeCalendarService.buildMonthGridDays(2026, 12, startWeekOnMonday = false, todayIso = "2026-12-22")
        assertTrue(sundayStart.size in setOf(35, 42))
        // Sunday=Nov 29, Monday=Nov 30, Tuesday=Dec 1 -> index 2 is Dec 1
        assertEquals("2026-12-01", sundayStart[2].dateIso)
        assertTrue(sundayStart.any { it.dateIso == "2026-12-22" && it.isToday })

        val mondayStart = HomeCalendarService.buildMonthGridDays(2026, 12, startWeekOnMonday = true, todayIso = "2026-12-22")
        // Monday=Nov 30, Tuesday=Dec 1 -> index 1 is Dec 1
        assertEquals("2026-12-01", mondayStart[1].dateIso)
    }

    @Test
    fun dailyChecklist_morningAutoResetUnchecksTasksOnlyOnNewDay() {
        val base = HomeHubConfig(
            notesPrefs = HomeNotesPrefs(
                checklist = listOf(
                    HomeChecklistItem("1", "Check RA dailies", isDone = true),
                    HomeChecklistItem("2", "Sync cloud saves", isDone = true)
                ),
                autoResetDailyChecklist = true,
                lastResetDateIso = "2026-12-21"
            )
        )

        // Same day -> no reset
        val (sameDay, sameChanged) = HomeHubViewModel.applyMorningChecklistResetIfNeeded(base, todayIso = "2026-12-21")
        assertFalse(sameChanged)
        assertTrue(sameDay.notesPrefs.checklist.all { it.isDone })

        // Next morning -> auto-unchecked!
        val (nextMorning, didReset) = HomeHubViewModel.applyMorningChecklistResetIfNeeded(base, todayIso = "2026-12-22")
        assertTrue(didReset)
        assertEquals("2026-12-22", nextMorning.notesPrefs.lastResetDateIso)
        assertTrue(nextMorning.notesPrefs.checklist.none { it.isDone })

        // Disabled toggle -> never resets
        val disabled = base.copy(notesPrefs = base.notesPrefs.copy(autoResetDailyChecklist = false))
        val (stillDone, disabledChanged) = HomeHubViewModel.applyMorningChecklistResetIfNeeded(disabled, todayIso = "2026-12-22")
        assertFalse(disabledChanged)
        assertTrue(stillDone.notesPrefs.checklist.all { it.isDone })
    }
}
