package com.example

import android.content.Context
import android.view.KeyEvent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.di.AppContainer
import com.example.data.local.GameEntity
import com.example.feature.settings.SettingsRowFocusedKey
import com.example.ui.components.CornerPromptTargetAlphaKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appName_isKoreDS() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("KoreDS", appName)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
    fun portraitPhone_autoActivatesAynThorDualScreenAndVirtualControllerDeck() {
        composeRule.onNodeWithTag("portrait_thor_simulator_host").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_top_16_9_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_middle_31_27_frame").assertIsDisplayed()
        composeRule.onNodeWithTag("virtual_thor_controller_deck").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_unified_slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
        composeRule.onNodeWithTag("header_display_mode_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("controller_prompt_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("companion_all_apps_button").assertDoesNotExist()

        // Startup lands on the dedicated Home dashboard while Companion + Virtual Thor deck are active
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("home_bento_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_companion_deck").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_sleep_screen_button").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_left_stick").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_dpad").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_btn_a").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_btn_b").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_btn_x").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_btn_y").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_right_stick").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_btn_l1").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_btn_r1").assertIsDisplayed()
        composeRule.onNodeWithTag("thor_btn_ayn").assertIsDisplayed()

        // Switching to Library shows pure-retro Console Folders with zero-redundancy 2nd-screen spotlight
        composeRule.onNodeWithTag("tab_local_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("local_search_input").assertDoesNotExist()
        composeRule.onNodeWithTag("companion_local_console_view").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_search_trigger").assertDoesNotExist()
        composeRule.onNodeWithTag("companion_quick_strip").assertDoesNotExist()

        // Exact 16:9 Top and full-width 31:27 Companion aspect ratios + vertical ordering above controller deck
        val topBounds = composeRule.onNodeWithTag("thor_top_16_9_frame").fetchSemanticsNode().boundsInRoot
        val middleBounds = composeRule.onNodeWithTag("thor_middle_31_27_frame").fetchSemanticsNode().boundsInRoot
        val deckTop = composeRule.onNodeWithTag("virtual_thor_controller_deck").fetchSemanticsNode().boundsInRoot.top
        assertEquals(topBounds.width, middleBounds.width, 1.5f)
        assertEquals(9f / 16f, topBounds.height / topBounds.width, 0.02f)
        assertEquals(27f / 31f, middleBounds.height / middleBounds.width, 0.02f)
        assertTrue("Top 16:9 frame should sit above Middle 31:27 frame", topBounds.top < middleBounds.top)
        assertTrue("Middle 31:27 frame should sit above Virtual Thor Deck", middleBounds.top < deckTop)

        // Companion Sleep blacks out the 31:27 screen, and pressing glowing center AYN button wakes/reclaims it
        composeRule.onNodeWithTag("companion_sleep_screen_button").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("thor_secondary_sleeping"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("thor_secondary_sleeping").assertIsDisplayed()

        composeRule.onNodeWithTag("thor_btn_ayn").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("bottom_companion_deck"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bottom_companion_deck").assertIsDisplayed()

        // Pressing AYN while Companion is awake jumps directly back to Home (Page 1)
        composeRule.onNodeWithTag("thor_btn_ayn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w420dp-h480dp-port")
    fun squareMultiWindow_staysInStandardModeInsteadOfCrammingThorRig() {
        composeRule.onNodeWithTag("portrait_thor_simulator_host").assertDoesNotExist()
        composeRule.onNodeWithTag("virtual_thor_controller_deck").assertDoesNotExist()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_local_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("local_search_toggle_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("local_search_input").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h380dp-land")
    fun landscapeHandheld_displays7PageTopBarWithoutLegacyShelvesOrAllAppsDrawerButton() {
        composeRule.onNodeWithTag("kore_unified_slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("library_shelves_strip").assertDoesNotExist()
        composeRule.onNodeWithTag("header_all_apps_button").assertDoesNotExist()
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
        composeRule.onNodeWithTag("portrait_thor_simulator_host").assertDoesNotExist()
        composeRule.onNodeWithTag("header_display_mode_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("tab_local_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("local_search_toggle_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("local_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("local_voice_search_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h768dp-land")
    fun sevenPages_navigateCleanlyWithIllustratedLoginsDownloadsAndroidPageAndPhysicalHomeRule() {
        // 1. Default startup is Home
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // 2. Android page renders dedicated All Apps Grid, filter chips, & compact search toggle
        composeRule.onNodeWithTag("tab_android").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("android_apps_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("android_apps_search_toggle_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("android_apps_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("android_filter_all").assertIsDisplayed()

        // 3. Cloud page renders illustrated in-page RomM login with Paste & Show Key controls
        composeRule.onNodeWithTag("tab_cloud_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("illustrated_service_login_card").assertIsDisplayed()
        composeRule.onNodeWithTag("cloud_login_url_input").assertIsDisplayed()
        composeRule.onNodeWithTag("cloud_login_password_input_paste_button").assertIsDisplayed()
        composeRule.onNodeWithTag("cloud_login_password_input_toggle_visibility_button").assertIsDisplayed()
        composeRule.onNodeWithTag("service_page_hide_hint_text").assertIsDisplayed()

        // 4. Trophies page renders illustrated in-page RetroAchievements login with Paste & Show Key controls
        composeRule.onNodeWithTag("tab_retro_achievements").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("illustrated_service_login_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ra_login_username_input").assertIsDisplayed()
        composeRule.onNodeWithTag("ra_login_apikey_input_paste_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ra_login_apikey_input_toggle_visibility_button").assertIsDisplayed()

        // 5. Downloads page renders RomM queue card, Libretro Artwork Scraper card, and KoreDS App Updates card
        composeRule.onNodeWithTag("tab_downloads").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("downloads_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("downloads_scraper_card").assertIsDisplayed()
        composeRule.onNodeWithTag("downloads_updates_card").performScrollTo().assertIsDisplayed()

        // 6. Back NEVER switches top-level pages anywhere
        dispatchKeyPress(KeyEvent.KEYCODE_BACK)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("downloads_screen").assertIsDisplayed()

        // 7. Physical KEYCODE_HOME jumps straight back to Home (Page 1)
        dispatchKeyPress(KeyEvent.KEYCODE_HOME)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w768dp-h1024dp-port")
    fun portraitTablet_staysFullWidthWithoutPhoneThorSimulator() {
        composeRule.onNodeWithTag("portrait_thor_simulator_host").assertDoesNotExist()
        composeRule.onNodeWithTag("virtual_thor_controller_deck").assertDoesNotExist()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("kore_unified_slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
    fun bottomCornerPrompts_hideOnActivityAndAppearAfter600msIdleWith25PercentOverlapGhosting() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("controller_prompt_bar").assertDoesNotExist()

        composeRule.mainClock.autoAdvance = false
        try {
            dispatchKeyPress(KeyEvent.KEYCODE_DPAD_LEFT)
            composeRule.mainClock.advanceTimeBy(100L)
            composeRule.onNodeWithTag("corner_prompt_bottom_left").assertDoesNotExist()
            composeRule.onNodeWithTag("corner_prompt_bottom_right").assertDoesNotExist()

            // At 450ms total elapsed (< 600ms idle threshold), corner prompts must still stay hidden
            composeRule.mainClock.advanceTimeBy(350L)
            composeRule.onNodeWithTag("corner_prompt_bottom_left").assertDoesNotExist()
            composeRule.onNodeWithTag("corner_prompt_bottom_right").assertDoesNotExist()

            // Past 600ms idle threshold, both bottom-left and bottom-right corner pills appear
            composeRule.mainClock.advanceTimeBy(250L)
            composeRule.mainClock.advanceTimeBy(200L)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("corner_prompt_bottom_left")).fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(hasTestTag("corner_prompt_bottom_right")).fetchSemanticsNodes().isNotEmpty()
        }

        val leftNode = composeRule.onNodeWithTag("corner_prompt_bottom_left")
        val rightNode = composeRule.onNodeWithTag("corner_prompt_bottom_right")
        leftNode.assertIsDisplayed()
        rightNode.assertIsDisplayed()
        leftNode.assert(SemanticsMatcher.expectValue(CornerPromptTargetAlphaKey, 1f))
        rightNode.assert(SemanticsMatcher.expectValue(CornerPromptTargetAlphaKey, 1f))

        val leftBounds = leftNode.fetchSemanticsNode().boundsInRoot
        val rightBounds = rightNode.fetchSemanticsNode().boundsInRoot
        assertTrue("Bottom-left pill should sit left of bottom-right pill", leftBounds.right < rightBounds.left)

        // Touching the primary screen switches to TOUCH mode and keeps corner prompts hidden even past 700ms idle
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_emulators").performClick()
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.mainClock.advanceTimeBy(750L)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("corner_prompt_bottom_left").assertDoesNotExist()
        composeRule.onNodeWithTag("corner_prompt_bottom_right").assertDoesNotExist()

        // Pressing a controller key switches back to CONTROLLER mode; after 600ms idle on bottom row,
        // corner prompts appear at 25% overlap ghosting alpha (0.25f)
        composeRule.mainClock.autoAdvance = false
        try {
            dispatchKeyPress(KeyEvent.KEYCODE_DPAD_RIGHT)
            composeRule.mainClock.advanceTimeBy(750L)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }

        composeRule.waitUntil(timeoutMillis = 3000) {
            val nodes = composeRule.onAllNodes(hasTestTag("corner_prompt_bottom_left")).fetchSemanticsNodes()
            nodes.isNotEmpty() &&
                nodes.first().config.getOrElseNullable(CornerPromptTargetAlphaKey) { null } == 0.25f
        }
        composeRule.onNodeWithTag("corner_prompt_bottom_left")
            .assert(SemanticsMatcher.expectValue(CornerPromptTargetAlphaKey, 0.25f))
        composeRule.onNodeWithTag("corner_prompt_bottom_right")
            .assert(SemanticsMatcher.expectValue(CornerPromptTargetAlphaKey, 0.25f))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
    fun gameCompanionSettingsStudio_rendersFullWidthAndOpensFullScreenLivePreviewWithDropDownPill() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dao = AppContainer.getInstance(context).database.koreDao()
        val testGameId = "test_companion_gba"

        runBlocking {
            dao.upsertGames(
                listOf(
                    GameEntity(
                        id = testGameId,
                        consoleSlug = "gba",
                        title = "Metroid Zero Mission",
                        cleanSearchTitle = "metroid zero mission",
                        filePath = "/storage/emulated/0/KoreDS/ROMs/gba/Metroid Zero Mission.gba",
                        fileName = "Metroid Zero Mission.gba",
                        fileSizeBytes = 8_388_608L,
                        lastPlayedAt = System.currentTimeMillis()
                    )
                )
            )
        }

        try {
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("tab_settings").performClick()
            composeRule.waitForIdle()

            // Navigate to dedicated Game Companion category in Settings rail
            composeRule.onNodeWithTag("settings_tab_game_companion").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("settings_game_companion_studio").assertIsDisplayed()
            composeRule.onNodeWithTag("companion_studio_overlay_switch").assertIsDisplayed().assertIsOn()

            // Open Live Interactive Preview -> 100% full-screen Companion Deck with temporary drop-down pill
            composeRule.onNodeWithTag("companion_studio_live_preview_button").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 3000) {
                composeRule.onAllNodes(hasTestTag("game_companion_deck")).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("game_companion_deck").assertIsDisplayed()
            composeRule.onNodeWithTag("companion_fullscreen_viewport").assertIsDisplayed()
            composeRule.onNodeWithTag("companion_home_tab").assertIsDisplayed()
            composeRule.onNodeWithTag("companion_page_dropdown_pill").assertIsDisplayed()

            // Tapping the visible drop-down pill opens the Customize / Reorder Tabs sheet
            composeRule.onNodeWithTag("companion_page_dropdown_pill").performClick()
            composeRule.waitUntil(timeoutMillis = 3000) {
                composeRule.onAllNodes(hasTestTag("companion_reorder_sheet")).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("companion_reorder_sheet").assertIsDisplayed()
        } finally {
            runBlocking {
                dao.deleteCompanionProfile(testGameId)
                dao.deleteGamesByIdsSafely(listOf(testGameId))
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
    fun settingsTab_collapsible30PercentWhiteIceRailShrinksEntersPaneReExpandsOnIconTapAndHidesOptionalPages() {
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()

        // 1. Starts in expanded 30% CATEGORY_RAIL with General live-previewed (no right-pane row focus ring yet)
        val expandedRailWidth = composeRule.onNodeWithTag("settings_category_rail")
            .fetchSemanticsNode().boundsInRoot.width
        assertTrue("Expanded 30% rail should be wide (got $expandedRailWidth px)", expandedRailWidth > 140f)
        composeRule.onNodeWithTag("settings_immersive_mode_switch").assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithTag("settings_row_immersive_mode")
            .assert(SemanticsMatcher.expectValue(SettingsRowFocusedKey, false))
        composeRule.onNodeWithTag("settings_tab_updates_about").assertIsDisplayed()

        // 2. Press D-pad Right -> shrinks rail to 56.dp icons (CATEGORY_CONTENT) and focuses Row 0
        dispatchKeyPress(KeyEvent.KEYCODE_DPAD_RIGHT)
        composeRule.waitForIdle()
        val shrunkRailWidth = composeRule.onNodeWithTag("settings_category_rail")
            .fetchSemanticsNode().boundsInRoot.width
        assertTrue("Shrunk icons-only rail must be narrower than expanded 30% rail", shrunkRailWidth < expandedRailWidth)
        composeRule.onNodeWithTag("settings_row_immersive_mode")
            .assert(SemanticsMatcher.expectValue(SettingsRowFocusedKey, true))

        // 3. Step Down to Display Mode (Row 1) and cycle Right -> Single-Screen, Left -> Auto
        dispatchKeyPress(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_row_display_mode")
            .assert(SemanticsMatcher.expectValue(SettingsRowFocusedKey, true))

        dispatchKeyPress(KeyEvent.KEYCODE_DPAD_RIGHT)
        composeRule.waitUntil(timeoutMillis = 3000) {
            runCatching {
                composeRule.onNodeWithTag("display_mode_single").assertIsSelected()
                true
            }.getOrDefault(false)
        }

        dispatchKeyPress(KeyEvent.KEYCODE_DPAD_LEFT)
        composeRule.waitUntil(timeoutMillis = 3000) {
            runCatching {
                composeRule.onNodeWithTag("display_mode_auto").assertIsSelected()
                true
            }.getOrDefault(false)
        }

        // 4. R2 is disabled in Settings (does NOT jump categories while inside General content)
        dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_R2)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_immersive_mode_switch").assertIsDisplayed()

        // 5. Tapping any icon on the shrunk 56.dp rail re-expands the 30% rail and selects that category
        composeRule.onNodeWithTag("settings_tab_controller").performClick()
        composeRule.waitForIdle()
        val reExpandedWidth = composeRule.onNodeWithTag("settings_category_rail")
            .fetchSemanticsNode().boundsInRoot.width
        assertTrue("Tapping shrunk rail icon must re-expand 30% rail", reExpandedWidth > shrunkRailWidth)
        composeRule.onNodeWithTag("settings_swap_ab_signals_switch").assertIsDisplayed()

        // 6. Back on expanded rail is a strict no-op (never jumps out of Settings)
        dispatchKeyPress(KeyEvent.KEYCODE_BACK)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_category_rail").assertIsDisplayed()

        // 7. Toggling Show Cloud Page OFF hides tab_cloud_library while tab_downloads stays visible
        composeRule.onNodeWithTag("settings_tab_general").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_show_cloud_switch").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("tab_cloud_library")).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("tab_downloads").assertExists()
    }

    @Test
    fun mainActivity_isRegisteredAsHomeLauncher() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_HOME)
        val matches = context.packageManager.queryIntentActivities(homeIntent, 0)
        assertTrue(
            "MainActivity should register CATEGORY_HOME to act as a default Home launcher",
            matches.any { it.activityInfo.packageName == context.packageName }
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
    fun extendedTopBar_zeroScrollLogins_andEmulatorManagerFullControllerCuj() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dao = AppContainer.getInstance(context).database.koreDao()
        val seededIds = listOf("test_emu_gba", "test_emu_snes")

        runBlocking {
            dao.upsertGames(
                listOf(
                    GameEntity(
                        id = "test_emu_gba",
                        consoleSlug = "gba",
                        title = "Metroid Fusion",
                        cleanSearchTitle = "metroid fusion",
                        filePath = "/storage/emulated/0/KoreDS/ROMs/gba/Metroid Fusion.gba",
                        fileName = "Metroid Fusion.gba",
                        fileSizeBytes = 8_388_608L
                    ),
                    GameEntity(
                        id = "test_emu_snes",
                        consoleSlug = "snes",
                        title = "Super Metroid",
                        cleanSearchTitle = "super metroid",
                        filePath = "/storage/emulated/0/KoreDS/ROMs/snes/Super Metroid.sfc",
                        fileName = "Super Metroid.sfc",
                        fileSizeBytes = 3_145_728L
                    )
                )
            )
        }

        try {
            composeRule.waitForIdle()

            // 1. Condensed top-left pages bar displays all 7 page icons while showing only the active page title
            listOf(
                "tab_home",
                "tab_local_library",
                "tab_android",
                "tab_cloud_library",
                "tab_retro_achievements",
                "tab_downloads",
                "tab_settings"
            ).forEach { tag ->
                composeRule.onNodeWithTag(tag).assertIsDisplayed()
            }
            composeRule.onNodeWithText("Home", useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithText("Downloads", useUnmergedTree = true).assertDoesNotExist()

            // 2. Frameless Cloud & Trophies login pages fit 100% inside viewport with zero scrolling required
            val deckHeight = composeRule.onNodeWithTag("main_app_deck").fetchSemanticsNode().boundsInRoot.bottom

            composeRule.onNodeWithTag("tab_cloud_library").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("cloud_login_url_input").assertIsDisplayed()
            composeRule.onNodeWithTag("cloud_connect_button").assertIsDisplayed()
            val cloudHintBottom = composeRule.onNodeWithTag("service_page_hide_hint_text")
                .assertIsDisplayed()
                .fetchSemanticsNode().boundsInRoot.bottom
            assertTrue(
                "Cloud hide-page hint bottom ($cloudHintBottom) must fit inside viewport ($deckHeight) without scrolling",
                cloudHintBottom <= deckHeight + 1f
            )

            composeRule.onNodeWithTag("tab_retro_achievements").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("ra_login_username_input").assertIsDisplayed()
            composeRule.onNodeWithTag("ra_connect_button").assertIsDisplayed()
            val raHintBottom = composeRule.onNodeWithTag("service_page_hide_hint_text")
                .assertIsDisplayed()
                .fetchSemanticsNode().boundsInRoot.bottom
            assertTrue(
                "Trophies hide-page hint bottom ($raHintBottom) must fit inside viewport ($deckHeight) without scrolling",
                raHintBottom <= deckHeight + 1f
            )

            // 3. Navigate via Settings -> Emulators -> controller Confirm into Emulator Manager
            composeRule.onNodeWithTag("tab_settings").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("settings_tab_emulators").performClick()
            composeRule.waitForIdle()

            // Default Nintendo layout: KEYCODE_BUTTON_B = Confirm, KEYCODE_BUTTON_A = Back
            dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_B)
            composeRule.waitUntil(timeoutMillis = 3000) {
                composeRule.onAllNodes(hasTestTag("emulator_manager_screen")).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("emulator_manager_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("manager_console_row_gba").assertIsDisplayed()
            composeRule.onNodeWithTag("manager_console_row_snes").assertIsDisplayed()
            composeRule.onNodeWithTag("emulator_manager_detail_pane").assertIsDisplayed()

            // Step Down in CONSOLE_LIST, then D-pad Right into DETAIL_PANE ("Change" button at row 0, col 0)
            dispatchKeyPress(KeyEvent.KEYCODE_DPAD_DOWN)
            composeRule.waitForIdle()
            dispatchKeyPress(KeyEvent.KEYCODE_DPAD_RIGHT)
            composeRule.waitForIdle()

            // Press Confirm in DETAIL_PANE -> opens UnifiedEmulatorPickerDialog!
            dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_B)
            composeRule.waitUntil(timeoutMillis = 3000) {
                composeRule.onAllNodes(hasTestTag("unified_emulator_picker_dialog")).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithTag("unified_emulator_picker_dialog").assertIsDisplayed()

            // Press R2 inside picker to switch tab to Standalone, then Confirm to assign & close picker
            dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_R2)
            composeRule.waitForIdle()
            dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_B)
            composeRule.waitUntil(timeoutMillis = 3000) {
                composeRule.onAllNodes(hasTestTag("unified_emulator_picker_dialog")).fetchSemanticsNodes().isEmpty()
            }

            // First Back (Nintendo KEYCODE_BUTTON_A) unwinds DETAIL_PANE -> CONSOLE_LIST while staying in Emulator Manager
            dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_A)
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("emulator_manager_screen").assertIsDisplayed()

            // Second Back exits Emulator Manager cleanly back to Settings -> Emulators
            dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_A)
            composeRule.waitUntil(timeoutMillis = 3000) {
                composeRule.onAllNodes(hasTestTag("emulator_manager_screen")).fetchSemanticsNodes().isEmpty()
            }
            composeRule.onNodeWithTag("settings_category_rail").assertIsDisplayed()
        } finally {
            runBlocking {
                dao.deleteGamesByIdsSafely(seededIds)
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
    fun quickSettingsBlade_opensOnStartTap_trapsTabSwitching_andDismissesOnBackOrStart() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_settings_blade").assertDoesNotExist()

        // Tap START (< 400ms) opens the Right-Side Quick Settings Blade
        dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_START)
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("quick_settings_blade")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("quick_settings_blade").assertIsDisplayed()

        // While Quick Settings Blade is open, R1 must stay trapped and NOT switch tabs away from Home
        dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_R1)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_settings_blade").assertIsDisplayed()
        composeRule.onNodeWithTag("home_screen").assertIsDisplayed()

        // Pressing Back dismisses the Quick Settings Blade cleanly
        dispatchKeyPress(KeyEvent.KEYCODE_BACK)
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("quick_settings_blade")).fetchSemanticsNodes().isEmpty()
        }

        // Second Tap START opens it again, and Tap START closes it
        dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_START)
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("quick_settings_blade")).fetchSemanticsNodes().isNotEmpty()
        }
        dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_START)
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("quick_settings_blade")).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
    fun updatesSettingsCard_hidesRepoAndTokenFieldsAndShowsManualScanButton() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_tab_updates_about").performClick()
        composeRule.waitForIdle()

        // Repo and token input boxes are removed cleanly
        composeRule.onNodeWithTag("settings_github_repo_input").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_github_token_input").assertDoesNotExist()

        // Pre-release toggle, auto-check toggle, and manual Scan for Updates button are shown
        composeRule.onNodeWithTag("settings_github_prerelease_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_github_autocheck_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_github_check_button").performScrollTo().assertIsDisplayed()
    }

    private fun dispatchKeyPress(keyCode: Int) {
        composeRule.runOnIdle {
            val now = android.os.SystemClock.uptimeMillis()
            composeRule.activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            composeRule.activity.dispatchKeyEvent(KeyEvent(now + 10L, now + 10L, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
