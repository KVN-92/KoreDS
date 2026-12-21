package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
    fun mainTabs_andSplitSimulatorDeck_renderAndSwitchCleanly() {
        composeRule.onNodeWithTag("console_folders_grid").assertIsDisplayed()

        // Toggle Dual-Screen Split Preview Simulator (persisted via DataStore IO)
        composeRule.onNodeWithTag("split_simulator_toggle").performClick()
        composeRule.waitUntil(timeoutMillis = 3000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("bottom_companion_deck"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bottom_companion_deck").assertIsDisplayed()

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
    }
}

