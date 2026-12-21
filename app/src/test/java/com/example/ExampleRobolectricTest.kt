package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertDoesNotExist()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
        composeRule.onNodeWithTag("header_display_mode_badge").assertIsDisplayed()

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
        org.junit.Assert.assertTrue("Top 16:9 frame should sit above Middle 31:27 frame", topBounds.top < middleBounds.top)
        org.junit.Assert.assertTrue("Middle 31:27 frame should sit above Virtual Thor Deck", middleBounds.top < deckTop)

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
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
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
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
    }

    @Test
    fun mainActivity_isRegisteredAsHomeLauncher() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_HOME)
        val matches = context.packageManager.queryIntentActivities(homeIntent, 0)
        org.junit.Assert.assertTrue(
            "MainActivity should register CATEGORY_HOME to act as a default Home launcher",
            matches.any { it.activityInfo.packageName == context.packageName }
        )
    }
}
