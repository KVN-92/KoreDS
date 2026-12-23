package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.local.GridDensity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.AndroidAppsScreen
import com.example.feature.library.ConsoleFolderItem
import com.example.feature.settings.SettingsToggleSwitch
import com.example.model.ConsoleCatalog
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.adaptive.KoreWidthClass
import com.example.ui.components.ConsoleFolderCard
import com.example.ui.components.ConsoleHardwareSilhouette
import com.example.ui.components.ConsoleHardwareSilhouetteArt
import com.example.ui.components.GamePosterCard
import com.example.ui.components.KoreAtmosphericBackdrop
import com.example.ui.components.KoreGameLaunchSurgeOverlay
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.components.silhouetteForConsoleSlug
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

    private fun sampleAdaptiveLayout(): KoreAdaptiveLayout = KoreAdaptiveLayout(
        windowWidth = 960.dp,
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

    @Test
    fun focusHalo_rendersFocusedTranslucentTileCleanlyWithoutShadowCrash() {
        var reduceMotion by mutableStateOf(false)
        var enable3dTilt by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            KoreDSTheme(reduceMotion = reduceMotion) {
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .size(width = 160.dp, height = 60.dp)
                        .koreConsoleFocusHalo(
                            focused = true,
                            shape = shape,
                            accentColor = Color(0xFFB388FF),
                            enableUnderGlow = true,
                            enable3dTilt = enable3dTilt
                        )
                        .clip(shape)
                        .background(Color(0xFF1A2236).copy(alpha = 0.65f))
                        .testTag("translucent_focus_tile")
                )
            }
        }

        // Animated flat tile (reduceMotion = false, enable3dTilt = false)
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("translucent_focus_tile").assertIsDisplayed()

        // Animated tilted card (reduceMotion = false, enable3dTilt = true)
        composeRule.runOnIdle { enable3dTilt = true }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithTag("translucent_focus_tile").assertIsDisplayed()

        // Reduced motion (reduceMotion = true)
        composeRule.runOnIdle { reduceMotion = true }
        composeRule.mainClock.advanceTimeBy(60L)
        composeRule.onNodeWithTag("translucent_focus_tile").assertIsDisplayed()
    }

    @Test
    fun androidAppsScreen_rendersFocusedTileAndRailCleanly() {
        val sampleApps = (0 until 25).map { idx ->
            val label = when {
                idx < 8 -> "Alpha ${idx + 1}"
                idx < 16 -> "Beta ${idx + 1}"
                else -> "Zeta ${idx + 1}"
            }
            InstalledAppInfo(packageName = "com.example.app$idx", label = label)
        }

        composeRule.setContent {
            KoreDSTheme(reduceMotion = true) {
                AndroidAppsScreen(
                    installedApps = sampleApps,
                    pinnedGames = emptyList(),
                    hiddenPackages = emptySet(),
                    inlineFeedback = null,
                    hapticsEnabled = false,
                    uiSoundsEnabled = false,
                    adaptiveLayout = sampleAdaptiveLayout(),
                    onEnsureAppsLoaded = {},
                    onSetTextEditing = {},
                    onHighlightedPackageChanged = {},
                    onLaunchPinnedGame = {},
                    onLaunchUnpinnedApp = {},
                    onTogglePinToHome = { _, _ -> },
                    onToggleHiddenPackage = { _, _ -> },
                    onOpenSystemSettings = {},
                    onSwitchDefaultHome = {}
                )
            }
        }

        composeRule.onNodeWithTag("android_apps_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("android_apps_alpha_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("android_app_card_com.example.app0").assertIsDisplayed()
        composeRule.onNodeWithTag("android_letter_badge_A", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("android_letter_badge_B", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun consoleHardwareSilhouetteArt_rendersAll30SilhouettesCleanly() {
        val slugsToRender = ConsoleCatalog.systems.map { it.slug } + "unknown_fallback"
        val covered = slugsToRender.map { silhouetteForConsoleSlug(it) }.toSet()
        org.junit.Assert.assertEquals(
            "Expected all 30 hardware silhouettes to be covered",
            ConsoleHardwareSilhouette.entries.toSet(),
            covered
        )

        var activeSlug by mutableStateOf(slugsToRender.first())
        var activeAccent by mutableStateOf(Color(0xFF00E5FF))

        composeRule.setContent {
            KoreDSTheme(reduceMotion = true) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .testTag("hardware_vector_host")
                ) {
                    ConsoleHardwareSilhouetteArt(
                        slug = activeSlug,
                        accentColor = activeAccent,
                        alpha = 1.0f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        slugsToRender.forEach { slug ->
            val accent = ConsoleCatalog.getBySlug(slug)?.let { Color(it.accentColorHex) } ?: Color(0xFF38BDF8)
            composeRule.runOnIdle {
                activeSlug = slug
                activeAccent = accent
            }
            composeRule.onNodeWithTag("hardware_vector_host").assertIsDisplayed()
        }
    }

    @Test
    fun consoleBootOverlay_rendersWhenVisibleAndSkipsWhenReduceMotion() {
        var visible by mutableStateOf(true)
        var reduceMotion by mutableStateOf(false)

        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.setContent {
                KoreDSTheme(reduceMotion = reduceMotion) {
                    com.example.ui.components.KoreConsoleBootOverlay(
                        visible = visible,
                        reduceMotion = reduceMotion,
                        uiSoundsEnabled = false,
                        onFinished = { visible = false }
                    )
                }
            }

            composeRule.mainClock.advanceTimeBy(150L)
            composeRule.onNodeWithTag("kore_console_boot_overlay").assertIsDisplayed()

            composeRule.mainClock.autoAdvance = true
            composeRule.runOnIdle {
                reduceMotion = true
                visible = true
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("kore_console_boot_overlay").assertDoesNotExist()
            org.junit.Assert.assertFalse(visible)
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
    }

    @Test
    fun unifiedSlimTopBar_rendersBorderlessFloatingTabsAndDispatchesClick() {
        val tabs = com.example.core.plugins.KoreTabRegistry().visibleTabs()
        var selectedTab by mutableStateOf(com.example.core.plugins.KoreTab.HOME)

        composeRule.setContent {
            KoreDSTheme(reduceMotion = true) {
                com.example.feature.shell.KoreUnifiedSlimTopBar(
                    tabs = tabs,
                    currentTab = selectedTab,
                    inputMode = com.example.feature.shell.ShellInputMode.CONTROLLER,
                    pageBadgeText = "01/03",
                    showSingleScreenUtilities = true,
                    deviceQuickStatus = com.example.system.DeviceQuickStatus(isWifiConnected = true),
                    batteryPercent = 88,
                    onSelectTab = { selectedTab = it }
                )
            }
        }

        composeRule.onNodeWithTag("kore_unified_slim_top_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("kore_landscape_top_page_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_console_page_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_local_library").performClick()
        org.junit.Assert.assertEquals(com.example.core.plugins.KoreTab.LOCAL_LIBRARY, selectedTab)
    }
}
