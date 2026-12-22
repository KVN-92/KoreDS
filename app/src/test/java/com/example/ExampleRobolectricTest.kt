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
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.feature.settings.SettingsRowFocusedKey
import com.example.ui.components.CornerPromptTargetAlphaKey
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
        composeRule.onNodeWithTag("library_shelves_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
        composeRule.onNodeWithTag("header_display_mode_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("controller_prompt_bar").assertDoesNotExist()

        // Both stacked screens + virtual AYN Thor deck controls are active simultaneously
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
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

        // Companion offloads search/scan cleanly off the Top Screen just like physical Thor hardware
        composeRule.onNodeWithTag("local_search_input").assertDoesNotExist()
        composeRule.onNodeWithTag("companion_search_trigger").assertIsDisplayed()

        // Exact 16:9 Top and full-width 31:27 Companion aspect ratios + vertical ordering above controller deck
        val topBounds = composeRule.onNodeWithTag("thor_top_16_9_frame").fetchSemanticsNode().boundsInRoot
        val middleBounds = composeRule.onNodeWithTag("thor_middle_31_27_frame").fetchSemanticsNode().boundsInRoot
        val deckTop = composeRule.onNodeWithTag("virtual_thor_controller_deck").fetchSemanticsNode().boundsInRoot.top
        assertEquals(topBounds.width, middleBounds.width, 1.5f)
        assertEquals(9f / 16f, topBounds.height / topBounds.width, 0.02f)
        assertEquals(27f / 31f, middleBounds.height / middleBounds.width, 0.02f)
        assertTrue("Top 16:9 frame should sit above Middle 31:27 frame", topBounds.top < middleBounds.top)
        assertTrue("Middle 31:27 frame should sit above Virtual Thor Deck", middleBounds.top < deckTop)

        // Companion Sleep blacks out the 31:27 screen, and pressing glowing center AYN button wakes/reclaims it like Home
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
    }

    @Test
    @Config(sdk = [36], qualifiers = "w420dp-h480dp-port")
    fun squareMultiWindow_staysInStandardModeInsteadOfCrammingThorRig() {
        composeRule.onNodeWithTag("portrait_thor_simulator_host").assertDoesNotExist()
        composeRule.onNodeWithTag("virtual_thor_controller_deck").assertDoesNotExist()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("local_search_input").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h380dp-land")
    fun landscapeHandheld_usesFullWidthFloatingTopBarAndHidesSingleModeBadge() {
        composeRule.onNodeWithTag("kore_unified_slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("library_shelves_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
        composeRule.onNodeWithTag("portrait_thor_simulator_host").assertDoesNotExist()
        composeRule.onNodeWithTag("header_display_mode_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("local_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("local_voice_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("header_all_apps_button").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h768dp-land")
    fun tabletAndUnfoldedFoldable_expandsFullWidthWithoutSidePane() {
        composeRule.onNodeWithTag("kore_unified_slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
        composeRule.onNodeWithTag("portrait_thor_simulator_host").assertDoesNotExist()
        composeRule.onNodeWithTag("header_display_mode_badge").assertDoesNotExist()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()

        // Single-screen tools stay restored on Primary since wide Side Pane is removed
        composeRule.onNodeWithTag("local_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("header_all_apps_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_apps_drawer_dialog").assertIsDisplayed()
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
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h540dp-land")
    fun bottomCornerPrompts_hideOnActivityAndAppearAfter600msIdleWith25PercentOverlapGhosting() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("controller_prompt_bar").assertDoesNotExist()

        // Trigger fresh controller activity and control clock manually
        composeRule.mainClock.autoAdvance = false
        try {
            dispatchKeyPress(KeyEvent.KEYCODE_DPAD_LEFT)
            composeRule.mainClock.advanceTimeBy(100L)
            composeRule.onNodeWithTag("corner_prompt_bottom_left").assertDoesNotExist()
            composeRule.onNodeWithTag("corner_prompt_bottom_right").assertDoesNotExist()

            // At 500ms total elapsed (< 600ms idle threshold), corner prompts must still stay hidden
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

        // Navigate to Settings -> Emulators (single-row tab, so focused Row 0 is also the bottom row)
        // to verify bottom-row cursor overlap attenuates corner prompt target alpha to 0.25f (25%)
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_emulators").performClick()
        composeRule.waitForIdle()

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
    fun settingsTab_supportsRowByRowDpadNavigationOptionCyclingAndDefaultImmersionMode() {
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()

        // Immersion Mode is ON by default, and obsolete Hide Empty Consoles toggle is gone
        composeRule.onNodeWithTag("settings_immersive_mode_switch").assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithTag("settings_hide_empty_switch").assertDoesNotExist()
        composeRule.onNodeWithTag("settings_row_immersive_mode")
            .assert(SemanticsMatcher.expectValue(SettingsRowFocusedKey, true))

        // Press D-pad Down -> moves focus from Immersion Mode (Row 0) to Display Mode (Row 1)
        dispatchKeyPress(KeyEvent.KEYCODE_DPAD_DOWN)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_row_immersive_mode")
            .assert(SemanticsMatcher.expectValue(SettingsRowFocusedKey, false))
        composeRule.onNodeWithTag("settings_row_display_mode")
            .assert(SemanticsMatcher.expectValue(SettingsRowFocusedKey, true))

        // Press D-pad Right -> cycles Display Mode from AUTO to SINGLE_SCREEN (persisted via DataStore IO)
        dispatchKeyPress(KeyEvent.KEYCODE_DPAD_RIGHT)
        composeRule.waitUntil(timeoutMillis = 3000) {
            runCatching {
                composeRule.onNodeWithTag("display_mode_single").assertIsSelected()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("display_mode_single").assertIsSelected()

        // Press D-pad Left -> cycles Display Mode back from SINGLE_SCREEN to AUTO
        dispatchKeyPress(KeyEvent.KEYCODE_DPAD_LEFT)
        composeRule.waitUntil(timeoutMillis = 3000) {
            runCatching {
                composeRule.onNodeWithTag("display_mode_auto").assertIsSelected()
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("display_mode_auto").assertIsSelected()

        // Press R2 -> switches Settings category from General to Controller
        dispatchKeyPress(KeyEvent.KEYCODE_BUTTON_R2)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_swap_ab_signals_switch").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_row_button_layout")
            .assert(SemanticsMatcher.expectValue(SettingsRowFocusedKey, true))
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

    private fun dispatchKeyPress(keyCode: Int) {
        composeRule.runOnIdle {
            val now = android.os.SystemClock.uptimeMillis()
            composeRule.activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            composeRule.activity.dispatchKeyEvent(KeyEvent(now + 10L, now + 10L, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }
}
