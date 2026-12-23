package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.local.ConsoleBackdropStyle
import com.example.data.local.GameEntity
import com.example.feature.library.ConsoleFolderItem
import com.example.feature.settings.SettingsToggleSwitch
import com.example.model.ConsoleCatalog
import com.example.ui.components.ConsoleFolderCard
import com.example.ui.components.GamePosterCard
import com.example.ui.components.KoreAtmosphericBackdrop
import com.example.ui.components.KoreGameLaunchSurgeOverlay
import com.example.ui.theme.KoreDSTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h600dp-land")
class ConsolePolishRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleGame(id: String = "gba_unscraped_1") = GameEntity(
        id = id,
        consoleSlug = "gba",
        title = "Golden Sun",
        cleanSearchTitle = "golden sun",
        filePath = "/storage/emulated/0/KoreDS/ROMs/gba/Golden Sun.gba",
        fileName = "Golden Sun.gba",
        fileSizeBytes = 8_388_608L,
        boxartUrl = null,
        titleScreenUrl = null
    )

    @Test
    fun atmosphericBackdrop_rendersAllFourStylesCleanly() {
        var activeStyle by mutableStateOf(ConsoleBackdropStyle.SILK_WAVES)
        composeRule.setContent {
            KoreDSTheme(reduceMotion = true, backdropStyle = activeStyle) {
                Box(modifier = Modifier.fillMaxSize().testTag("backdrop_host")) {
                    KoreAtmosphericBackdrop(
                        artModel = null,
                        tintColor = Color(0xFF00E5FF),
                        enabled = true,
                        reduceMotion = true,
                        backdropStyle = activeStyle
                    )
                }
            }
        }

        ConsoleBackdropStyle.entries.forEach { style ->
            composeRule.runOnIdle { activeStyle = style }
            composeRule.onNodeWithTag("backdrop_host").assertIsDisplayed()
        }
    }

    @Test
    fun consoleFolderCard_withoutCoverRendersHardwareSilhouetteCard() {
        val gba = ConsoleCatalog.getBySlug("gba")!!
        val folder = ConsoleFolderItem(
            system = gba,
            gameCount = 12,
            customCoverUri = null,
            preferredPresetId = null,
            customEmulatorPackage = null
        )

        composeRule.setContent {
            KoreDSTheme(reduceMotion = true) {
                ConsoleFolderCard(
                    item = folder,
                    isHighlighted = true,
                    hapticsEnabled = false,
                    uiSoundsEnabled = false,
                    onFocused = {},
                    onClick = {},
                    modifier = Modifier.width(220.dp)
                )
            }
        }

        composeRule.onNodeWithTag("console_card_gba").assertIsDisplayed()
    }

    @Test
    fun gamePosterCard_showsTitleOverlayOnlyWhenHighlightedInSingleScreenMode() {
        val game = sampleGame()
        val gba = ConsoleCatalog.getBySlug("gba")
        var isHighlighted by mutableStateOf(false)
        var pureArtMode by mutableStateOf(false)

        composeRule.setContent {
            KoreDSTheme(reduceMotion = true) {
                GamePosterCard(
                    game = game,
                    consoleSystem = gba,
                    isHighlighted = isHighlighted,
                    hapticsEnabled = false,
                    uiSoundsEnabled = false,
                    pureArtMode = pureArtMode,
                    cardHeight = 160.dp,
                    onFocused = {},
                    onClick = {},
                    modifier = Modifier.size(width = 120.dp, height = 160.dp)
                )
            }
        }

        // Unfocused in Single-Screen mode: pure art / bespoke placeholder, no title overlay
        composeRule.onNodeWithTag("game_card_focus_title_overlay", useUnmergedTree = true).assertDoesNotExist()

        // Focused in Single-Screen mode: sleek bottom gradient title overlay appears
        composeRule.runOnIdle {
            isHighlighted = true
            pureArtMode = false
        }
        composeRule.onNodeWithTag("game_card_focus_title_overlay", useUnmergedTree = true).assertIsDisplayed()

        // Focused in Dual-Screen mode (pureArtMode = true): stays 100% pure art
        composeRule.runOnIdle {
            isHighlighted = true
            pureArtMode = true
        }
        composeRule.onNodeWithTag("game_card_focus_title_overlay", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun gameLaunchSurgeOverlay_visibleWhenLaunchingAndSkippedWhenReduceMotion() {
        var launchingGame by mutableStateOf<GameEntity?>(sampleGame())
        var reduceMotion by mutableStateOf(false)

        composeRule.setContent {
            KoreDSTheme(reduceMotion = true) {
                KoreGameLaunchSurgeOverlay(
                    game = launchingGame,
                    accentColor = Color(0xFF00E5FF),
                    reduceMotion = reduceMotion,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        composeRule.onNodeWithTag("kore_game_launch_surge").assertIsDisplayed()

        composeRule.runOnIdle { reduceMotion = true }
        composeRule.onNodeWithTag("kore_game_launch_surge").assertDoesNotExist()
    }

    @Test
    fun sculptedSettingsToggleSwitch_preservesSwitchSemanticsAndToggles() {
        var checked by mutableStateOf(false)
        composeRule.setContent {
            KoreDSTheme(reduceMotion = true) {
                SettingsToggleSwitch(
                    checked = checked,
                    onCheckedChange = { checked = it },
                    modifier = Modifier.testTag("test_console_switch")
                )
            }
        }

        composeRule.onNodeWithTag("test_console_switch").assertIsOff()
        composeRule.onNodeWithTag("test_console_switch").performClick()
        composeRule.onNodeWithTag("test_console_switch").assertIsOn()
        composeRule.onNodeWithTag("test_console_switch").performClick()
        composeRule.onNodeWithTag("test_console_switch").assertIsOff()
    }
}
