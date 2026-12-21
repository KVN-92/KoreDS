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
    fun portraitPhone_usesBottomNavigationBarAndSwitchesTabsAndDensity() {
        composeRule.onNodeWithTag("kore_bottom_navigation_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()

        // Single-Screen mode must hide all dual-screen chrome AND restore offloaded Local Library controls on Primary
        composeRule.onNodeWithTag("split_simulator_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("bottom_companion_deck").assertDoesNotExist()
        composeRule.onNodeWithTag("local_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("local_voice_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("scan_folders_button").assertIsDisplayed()
        composeRule.onNodeWithTag("scrape_all_button").assertIsDisplayed()

        // Navigate across Cloud Library, RetroAchievements, and Settings tabs
        composeRule.onNodeWithTag("tab_cloud_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cloud_configure_romm_button")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("tab_retro_achievements").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ra_configure_button")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()

        // In Single-Screen mode, dual-screen settings & overlay permission must stay hidden
        composeRule.onNodeWithTag("display_mode_auto").assertIsDisplayed()
        composeRule.onNodeWithTag("display_mode_single").assertIsDisplayed()
        composeRule.onNodeWithTag("display_mode_dual").assertIsDisplayed()
        composeRule.onNodeWithTag("swap_primary_secondary_toggle").assertDoesNotExist()
        composeRule.onNodeWithTag("dual_screen_hardware_status_row").assertDoesNotExist()

        // Refresh Rate selector (30 / 60 / 120 Hz) is visible in Single-Screen mode
        composeRule.onNodeWithTag("refresh_rate_30").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("refresh_rate_120").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("refresh_rate_60").performScrollTo().assertIsDisplayed().performClick()

        composeRule.onNodeWithTag("density_compact").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("settings_list").performScrollToIndex(1)
        composeRule.onNodeWithTag("permissions_hub_card").assertIsDisplayed()
        composeRule.onNodeWithTag("permission_set_default_home").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("perm_row_overlay").assertDoesNotExist()
        composeRule.onNodeWithTag("toggle_persistent_overlay").assertDoesNotExist()

        // Switch to Dual-Screen mode inside Settings -> Settings Companion Telemetry, Storage Meter, Pad Test & Swap appear
        composeRule.onNodeWithTag("settings_list").performScrollToIndex(0)
        composeRule.onNodeWithTag("display_mode_dual").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("bottom_companion_deck"))
                .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(hasTestTag("swap_primary_secondary_toggle"))
                    .fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodes(hasTestTag("companion_settings_telemetry"))
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bottom_companion_deck").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_settings_telemetry").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_storage_meter").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_pad_test_toggle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("companion_pad_test_toggle").performClick()
        composeRule.waitForIdle()

        val unswappedMainTop = composeRule.onNodeWithTag("main_app_deck").fetchSemanticsNode().boundsInRoot.top
        val unswappedCompanionTop = composeRule.onNodeWithTag("bottom_companion_deck").fetchSemanticsNode().boundsInRoot.top
        org.junit.Assert.assertTrue(
            "Before swapping, MainAppDeck should sit above BottomCompanionDeck",
            unswappedMainTop < unswappedCompanionTop
        )

        // Enable Settings-only Swap Primary & Secondary Screens -> Companion moves above Main App Shell (with Settings!)
        composeRule.onNodeWithTag("swap_primary_secondary_toggle").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            val mainTop = composeRule.onNodeWithTag("main_app_deck").fetchSemanticsNode().boundsInRoot.top
            val companionTop = composeRule.onNodeWithTag("bottom_companion_deck").fetchSemanticsNode().boundsInRoot.top
            companionTop < mainTop
        }

        // Verify zero-redundancy offloading on Local Library in Dual-Screen mode
        composeRule.onNodeWithTag("tab_local_library").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("companion_search_trigger"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("local_search_input").assertDoesNotExist()
        composeRule.onNodeWithTag("scan_folders_button").assertDoesNotExist()
        composeRule.onNodeWithTag("scrape_all_button").assertDoesNotExist()
        composeRule.onNodeWithTag("companion_search_trigger").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_scan_button").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_scrape_button").assertIsDisplayed()

        // Clean up DataStore state back to default AUTO + unswapped so subsequent tests start fresh
        composeRule.onNodeWithTag("tab_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("swap_primary_secondary_toggle").performScrollTo().performClick()
        composeRule.onNodeWithTag("display_mode_auto").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("bottom_companion_deck"))
                .fetchSemanticsNodes().isEmpty()
        }

        // Switching back to Single-Screen automatically restores Local Library controls on Primary
        composeRule.onNodeWithTag("tab_local_library").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(hasTestTag("local_search_input"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("local_search_input").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h380dp-land")
    fun landscapeHandheld_usesNavigationRailWithoutCrampingGrid() {
        composeRule.onNodeWithTag("kore_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("local_voice_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("side_companion_pane").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h768dp-land")
    fun tabletAndUnfoldedFoldable_usesNavigationRailAndAutoSideDetailPane() {
        composeRule.onNodeWithTag("kore_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("side_companion_pane").assertIsDisplayed()

        // Side companion pane offloads Local Library search & utility buttons off Primary
        composeRule.onNodeWithTag("local_search_input").assertDoesNotExist()
        composeRule.onNodeWithTag("companion_search_trigger").assertIsDisplayed()

        // Dedicated All Apps shortcut on companion deck opens searchable All Apps launcher drawer on Primary
        composeRule.onNodeWithTag("companion_all_apps_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("all_apps_drawer_dialog").assertIsDisplayed()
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
