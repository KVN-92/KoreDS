package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.example.data.launcher.DetectedRetroArchCore
import com.example.data.launcher.DetectedRetroArchInstall
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.ObtainiumEmulationPackCatalog
import com.example.data.local.GameEntity
import com.example.feature.emulator.UnifiedEmulatorPickerDialog
import com.example.model.ConsoleCatalog
import com.example.ui.theme.KoreDSTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h800dp-land")
class EmulatorRecommendationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun loadBundledPack() = ObtainiumEmulationPackCatalog.parsePackJson(
        listOf(
            File("src/main/assets/${ObtainiumEmulationPackCatalog.BUNDLED_ASSET_NAME}"),
            File("app/src/main/assets/${ObtainiumEmulationPackCatalog.BUNDLED_ASSET_NAME}")
        ).first { it.isFile }.readText()
    )!!

    @Test
    fun missingEmulatorPicker_showsObtainiumAttributionConfirmsCoreAndRevealsLaunchNowBanner() {
        val pack = loadBundledPack()
        val raInstall = DetectedRetroArchInstall(
            variant = ConsoleCatalog.retroArchVariants.first { it.packageName == "com.retroarch.aarch64" },
            configFilePath = null,
            coreDirectoryPath = null,
            infoDirectoryPath = null
        )
        var inventory by mutableStateOf(
            EmulatorInventorySnapshot(
                installedRetroArch = listOf(raInstall),
                detectedCores = emptyList(),
                installedStandalone = emptyList()
            )
        )
        var confirmedCoreCallback: String? = null
        var launchNowTriggered = false

        val sampleGame = GameEntity(
            id = "gba_test_1",
            consoleSlug = "gba",
            title = "Metroid Fusion",
            cleanSearchTitle = "metroid fusion",
            filePath = "/storage/emulated/0/KoreDS/ROMs/gba/Metroid Fusion.gba",
            fileName = "Metroid Fusion.gba",
            fileSizeBytes = 8_388_608L
        )

        composeRule.setContent {
            KoreDSTheme {
                UnifiedEmulatorPickerDialog(
                    consoleSlug = "gba",
                    consoleOverride = null,
                    inventory = inventory,
                    targetGame = sampleGame,
                    isMissingAlert = true,
                    packSnapshot = pack,
                    isDualScreenActive = false,
                    maxContentHeight = 620.dp,
                    onConfirmRetroArchCore = { coreFile ->
                        confirmedCoreCallback = coreFile
                    },
                    onLaunchResolvedNow = {
                        launchNowTriggered = true
                    },
                    onSelectAssignment = { _, _ -> },
                    onDismiss = {}
                )
            }
        }

        composeRule.waitForIdle()

        // 1. Auto tab shows Obtainium attribution footer and hides Launch Now banner until resolved
        composeRule.onNodeWithTag("obtainium_pack_attribution_footer", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("RJNY/Obtainium-Emulation-Pack", substring = true, useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeRule.onAllNodes(hasText("Installed ✓ — Launch Now")).fetchSemanticsNodes().isEmpty())

        // 2. Switch to RA Cores tab and confirm mGBA core via "I Already Installed This Core"
        composeRule.onNodeWithTag("picker_tab_ra_cores").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("picker_recommended_ra_cores_section", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_ra_core_mgba_libretro_android.so", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("mgba_libretro_android.so", confirmedCoreCallback)

        // 3. Simulate inventory refresh containing the user-confirmed core
        composeRule.runOnIdle {
            inventory = inventory.copy(
                detectedCores = listOf(
                    DetectedRetroArchCore(
                        coreFileName = "mgba_libretro_android.so",
                        displayName = "RetroArch (mGBA)",
                        presetId = "ra_mgba",
                        consoleSlugs = setOf("gba", "gb", "gbc"),
                        source = "Confirmed by you",
                        retroArchPackage = raInstall.variant.packageName,
                        isUserConfirmed = true
                    )
                )
            )
        }
        composeRule.waitForIdle()

        // 4. Launch Now banner and CONFIRMED BY YOU badge appear immediately
        composeRule.onNodeWithTag("picker_installed_launch_now_button", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("CONFIRMED BY YOU", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("picker_installed_launch_now_button", useUnmergedTree = true).performClick()
        assertTrue(launchNowTriggered)
    }
}
