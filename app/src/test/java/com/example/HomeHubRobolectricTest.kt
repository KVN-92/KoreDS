package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabRegistry
import com.example.data.local.GameEntity
import com.example.data.local.GridDensity
import com.example.feature.home.HomeCalendarPrefs
import com.example.feature.home.HomeCalendarReminder
import com.example.feature.home.HomeChecklistItem
import com.example.feature.home.HomeHubActions
import com.example.feature.home.HomeHubConfig
import com.example.feature.home.HomeHubPreset
import com.example.feature.home.HomeHubSettingsCard
import com.example.feature.home.HomeHubSheet
import com.example.feature.home.HomeHubUiState
import com.example.feature.home.HomeNotesPrefs
import com.example.feature.home.HomeScreen
import com.example.feature.home.HomeTopBarActions
import com.example.feature.home.HomeWeatherPrefs
import com.example.feature.home.HomeWidgetItem
import com.example.feature.home.HomeWidgetScreenTarget
import com.example.feature.home.HomeWidgetSize
import com.example.feature.home.HomeWidgetType
import com.example.feature.home.WeatherDailyEntry
import com.example.feature.home.WeatherForecastSnapshot
import com.example.feature.home.WeatherHourlyEntry
import com.example.feature.library.LocalLibraryDomain
import com.example.feature.library.LocalLibraryUiState
import com.example.feature.shell.KoreUnifiedSlimTopBar
import com.example.feature.shell.ShellInputMode
import com.example.system.DeviceQuickStatus
import com.example.system.HardwareTelemetrySnapshot
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.adaptive.KoreWidthClass
import com.example.ui.dualscreen.HomeCompanionView
import com.example.ui.theme.KoreDSTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeHubRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleAdaptiveLayout(): KoreAdaptiveLayout = KoreAdaptiveLayout(
        windowWidth = 900.dp,
        windowHeight = 600.dp,
        widthClass = KoreWidthClass.EXPANDED,
        isCompactHeight = false,
        gridDensity = GridDensity.COZY,
        isPortraitThorSimulator = false,
        consoleMinCellWidth = 148.dp,
        gameMinCellWidth = 126.dp,
        consoleCardHeight = 112.dp,
        gridSpacing = 12.dp,
        screenHorizontalPadding = 16.dp,
        onboardingHeroHeight = 180.dp,
        maxDialogListHeight = 320.dp,
        useCompactLocalToolbar = false,
        useTwoColumnSettings = true,
        useTwoColumnRaGrid = true,
        showCompactPromptBar = false
    )

    private fun sampleRecentGame(): GameEntity = GameEntity(
        id = "gba::metroid",
        consoleSlug = "gba",
        title = "Metroid Fusion",
        cleanSearchTitle = "metroid fusion",
        filePath = "/roms/gba/Metroid Fusion.gba",
        fileName = "Metroid Fusion.gba",
        fileSizeBytes = 8_388_608L,
        lastPlayedAt = System.currentTimeMillis() - 60_000L,
        isFavorite = true
    )

    @Test
    fun singleScreenMode_foldsCompanionWidgetsAndSupportsResumeAndEditMode() {
        val recent = sampleRecentGame()
        val libraryState = LocalLibraryUiState(
            allGames = listOf(recent),
            libraryStats = LocalLibraryDomain.computeStats(listOf(recent))
        )
        var resumedGameId: String? = null
        var hubState by mutableStateOf(
            HomeHubUiState(
                config = HomeHubConfig(
                    widgets = listOf(
                        HomeWidgetItem("w_recent", HomeWidgetType.RECENT_GAMES.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
                        HomeWidgetItem("w_weather", HomeWidgetType.WEATHER.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
                        HomeWidgetItem("w_notes", HomeWidgetType.QUICK_NOTES.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.AUTO.id)
                    ),
                    notesPrefs = HomeNotesPrefs(
                        checklist = listOf(HomeChecklistItem("t1", "Beat Boss Rush", isDone = false))
                    )
                )
            )
        )

        var isSearchBarVisible by mutableStateOf(false)
        val tabs = KoreTabRegistry().visibleTabs()

        composeRule.setContent {
            KoreDSTheme {
                Column {
                    KoreUnifiedSlimTopBar(
                        tabs = tabs,
                        currentTab = KoreTab.HOME,
                        inputMode = ShellInputMode.TOUCH,
                        pageBadgeText = null,
                        showSingleScreenUtilities = true,
                        deviceQuickStatus = DeviceQuickStatus(),
                        onSelectTab = {},
                        trailingActions = {
                            HomeTopBarActions(
                                isSearchVisible = isSearchBarVisible,
                                hasSearchQuery = false,
                                isEditMode = hubState.isEditMode,
                                onToggleSearch = { isSearchBarVisible = !isSearchBarVisible },
                                onToggleEditMode = { hubState = hubState.copy(isEditMode = !hubState.isEditMode) }
                            )
                        }
                    )
                    HomeScreen(
                        uiState = libraryState,
                        showHiddenGames = false,
                        showCloudPage = true,
                        hapticsEnabled = false,
                        uiSoundsEnabled = false,
                        isDualCompanionVisible = false,
                        adaptiveLayout = sampleAdaptiveLayout(),
                        voiceSearchState = VoiceSearchState.Idle,
                        hubState = hubState,
                        hubActions = HomeHubActions(
                            onToggleEditMode = { hubState = hubState.copy(isEditMode = !hubState.isEditMode) },
                            onSetEditMode = { hubState = hubState.copy(isEditMode = it) },
                            onToggleChecklistItem = { itemId ->
                                val updated = hubState.config.notesPrefs.checklist.map {
                                    if (it.id == itemId) it.copy(isDone = !it.isDone) else it
                                }
                                hubState = hubState.copy(
                                    config = hubState.config.copy(
                                        notesPrefs = hubState.config.notesPrefs.copy(checklist = updated)
                                    )
                                )
                            }
                        ),
                        telemetry = HardwareTelemetrySnapshot(batteryPercent = 18, batteryTempCelsius = 43.2f),
                        externalSearchBarVisible = isSearchBarVisible,
                        onSearchBarVisibleChanged = { isSearchBarVisible = it },
                        onSearchQueryChanged = {},
                        onVoiceSearchClick = {},
                        onSetTextEditing = {},
                        onGameFocused = {},
                        onHighlightedAndroidPackageChanged = {},
                        onLaunchGame = { resumedGameId = it.id },
                        onToggleFavorite = {},
                        onUnpinAndroidApp = {},
                        onOpenQuickActions = {},
                        onTriggerSurpriseMe = {},
                        onOpenCollectionsManager = {},
                        onNavigateToLibrary = {},
                        onNavigateToAndroid = {},
                        onNavigateToCloud = {},
                        onNavigateToStorageSettings = {}
                    )
                }
            }
        }

        // Legacy "Home Hub" header bar is removed and actions live in the top bar
        composeRule.onNodeWithText("Home Hub").assertDoesNotExist()
        composeRule.onNodeWithTag("home_search_toggle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_edit_toggle_button").assertIsDisplayed()

        // Console OS Cinema Hero + lower frameless ribbon render on entry
        composeRule.onNodeWithTag("home_cinema_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("home_hero_ribbon").assertIsDisplayed()

        // One-tap Resume button on Cinema Hero launches the most recent game
        composeRule.onNodeWithTag("home_resume_last_game_button").performClick()
        assertEquals("gba::metroid", resumedGameId)

        // Opening the single-screen Hardware Utility Dock reveals Main + folded Companion/Auto widgets
        composeRule.onNodeWithTag("home_utility_dock_toggle").performClick()
        composeRule.onNodeWithTag("home_utility_dock").assertIsDisplayed()
        composeRule.onNodeWithTag("home_widget_card_w_recent").assertIsDisplayed()
        val weatherBounds = composeRule.onNodeWithTag("home_widget_card_w_weather").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val notesBounds = composeRule.onNodeWithTag("home_widget_card_w_notes").assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Paired non-shelf cards should match heights (weather=${weatherBounds.height}, notes=${notesBounds.height})",
            abs(weatherBounds.height - notesBounds.height) <= 2f
        )

        // Direct on-Desk checklist ticking works without opening sheet
        composeRule.onNodeWithTag("home_notes_check_t1").performClick()
        assertTrue(hubState.config.notesPrefs.checklist.first().isDone)

        // Tapping top-bar Edit Home icon opens Edit Mode toolbar and per-widget resize/target pills
        composeRule.onNodeWithTag("home_edit_toggle_button").performClick()
        composeRule.onNodeWithTag("home_edit_toolbar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_edit_size_w_recent").assertIsDisplayed()
        composeRule.onNodeWithTag("home_edit_target_w_recent").assertIsDisplayed()
    }

    @Test
    fun expandedWeatherSheet_displaysHourlyAndFourDayOutlook() {
        val snapshot = WeatherForecastSnapshot(
            cityName = "Seattle",
            useFahrenheit = true,
            currentTemp = 54.0,
            feelsLikeTemp = 51.0,
            humidityPercent = 72,
            windSpeed = 7.0,
            weatherCode = 2,
            isDay = true,
            todayHigh = 56.0,
            todayLow = 44.0,
            hourly = listOf(WeatherHourlyEntry("2 PM", 54.0, 2, 15)),
            daily = listOf(
                WeatherDailyEntry("Today", 2, 56.0, 44.0),
                WeatherDailyEntry("Wed", 61, 51.0, 40.0)
            ),
            fetchedAtMs = System.currentTimeMillis()
        )
        var hubState by mutableStateOf(
            HomeHubUiState(
                config = HomeHubConfig(
                    widgets = listOf(
                        HomeWidgetItem("w_weather", HomeWidgetType.WEATHER.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id)
                    ),
                    weatherPrefs = HomeWeatherPrefs(
                        cityName = "Seattle",
                        latitude = 47.6,
                        longitude = -122.3,
                        useFahrenheitOverride = true,
                        cachedForecast = snapshot
                    )
                ),
                activeSheet = HomeHubSheet.Weather
            )
        )

        composeRule.setContent {
            KoreDSTheme {
                HomeScreen(
                    uiState = LocalLibraryUiState(),
                    showHiddenGames = false,
                    showCloudPage = true,
                    hapticsEnabled = false,
                    uiSoundsEnabled = false,
                    isDualCompanionVisible = false,
                    adaptiveLayout = sampleAdaptiveLayout(),
                    voiceSearchState = VoiceSearchState.Idle,
                    hubState = hubState,
                    hubActions = HomeHubActions(
                        onCloseSheet = { hubState = hubState.copy(activeSheet = HomeHubSheet.None) }
                    ),
                    onSearchQueryChanged = {},
                    onVoiceSearchClick = {},
                    onSetTextEditing = {},
                    onGameFocused = {},
                    onHighlightedAndroidPackageChanged = {},
                    onLaunchGame = {},
                    onToggleFavorite = {},
                    onUnpinAndroidApp = {},
                    onOpenQuickActions = {},
                    onTriggerSurpriseMe = {},
                    onOpenCollectionsManager = {},
                    onNavigateToLibrary = {},
                    onNavigateToAndroid = {},
                    onNavigateToCloud = {},
                    onNavigateToStorageSettings = {}
                )
            }
        }

        composeRule.onNodeWithTag("home_weather_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("HOURLY OUTLOOK").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("4-DAY FORECAST").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_weather_gps_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_weather_unit_toggle").assertIsDisplayed()
    }

    @Test
    fun companionHomeView_rendersCompanionWidgetsAndPinHubToggle() {
        var pinned by mutableStateOf(false)
        var clearedCompleted = false
        val hubState = HomeHubUiState(
            isCompanionHubPinned = pinned,
            config = HomeHubConfig(
                widgets = listOf(
                    HomeWidgetItem("w_clock", HomeWidgetType.CLOCK_GREETING.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.MAIN.id),
                    HomeWidgetItem("w_vitals", HomeWidgetType.DEVICE_VITALS.id, HomeWidgetSize.MEDIUM.id, HomeWidgetScreenTarget.COMPANION.id),
                    HomeWidgetItem("w_calendar", HomeWidgetType.CALENDAR.id, HomeWidgetSize.WIDE.id, HomeWidgetScreenTarget.COMPANION.id)
                ),
                calendarPrefs = HomeCalendarPrefs(
                    reminders = listOf(
                        HomeCalendarReminder("r1", "Weekly Tournament", "2026-12-22", "8 PM", isCompleted = true)
                    )
                )
            )
        )

        composeRule.setContent {
            KoreDSTheme {
                HomeCompanionView(
                    libraryStats = LocalLibraryDomain.computeStats(emptyList()),
                    isScanning = false,
                    hapticsEnabled = false,
                    hubState = hubState.copy(isCompanionHubPinned = pinned),
                    hubActions = HomeHubActions(
                        onToggleCompanionHubPinned = { pinned = !pinned },
                        onClearCompletedReminders = { clearedCompleted = true }
                    ),
                    telemetry = HardwareTelemetrySnapshot(batteryPercent = 15, batteryTempCelsius = 43.0f),
                    onSurpriseMe = {},
                    onOpenCollections = {},
                    onScanLibrary = {}
                )
            }
        }

        composeRule.onNodeWithTag("companion_home_view").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_home_pin_hub_button").performClick()
        assertTrue(pinned)
        composeRule.onNodeWithTag("companion_home_edit_button").assertIsDisplayed()

        // Controller Shortcuts card is tucked behind the ? Controls popup button
        composeRule.onNodeWithTag("companion_home_controls_guide").assertDoesNotExist()
        composeRule.onNodeWithTag("companion_home_controls_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("companion_home_controls_guide").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close shortcuts").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("companion_home_controls_guide").assertDoesNotExist()

        composeRule.onNodeWithTag("home_widget_card_w_vitals").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home_widget_vitals", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("home_calendar_clear_completed").performScrollTo().performClick()
        assertTrue(clearedCompleted)
    }

    @Test
    fun settingsHomeHubCard_displaysPresetsAndCustomizeAction() {
        var selectedPreset: HomeHubPreset? = null
        var customizeClicked = false

        composeRule.setContent {
            KoreDSTheme {
                HomeHubSettingsCard(
                    hubState = HomeHubUiState(),
                    onApplyPreset = { selectedPreset = it },
                    onSetTransparentCards = {},
                    onCustomizeHomeNow = { customizeClicked = true },
                    onResetHomeToDefault = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_home_hub_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_home_preset_PURE_GAMING").performClick()
        assertEquals(HomeHubPreset.PURE_GAMING, selectedPreset)

        composeRule.onNodeWithTag("settings_customize_home_button").performClick()
        assertTrue(customizeClicked)
    }
}
