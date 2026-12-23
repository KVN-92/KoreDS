package com.example

import com.example.data.launcher.DetectedRetroArchInstall
import com.example.data.launcher.DetectedStandaloneEmulator
import com.example.data.launcher.EmulatorAssignment
import com.example.data.launcher.EmulatorInventoryScanner
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.EmulatorRecommendationEngine
import com.example.data.launcher.ObtainiumEmulationPackCatalog
import com.example.data.launcher.ResolutionSource
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.model.ConsoleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class ObtainiumLocalEmulatorUnitTest {

    private fun loadBundledPackJson(): String {
        val candidates = listOf(
            File("src/main/assets/${ObtainiumEmulationPackCatalog.BUNDLED_ASSET_NAME}"),
            File("app/src/main/assets/${ObtainiumEmulationPackCatalog.BUNDLED_ASSET_NAME}")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Bundled Obtainium asset not found in ${candidates.map { it.path }}")
        return file.readText()
    }

    private fun retroArch64Install() = DetectedRetroArchInstall(
        variant = ConsoleCatalog.retroArchVariants.first { it.packageName == "com.retroarch.aarch64" },
        configFilePath = null,
        coreDirectoryPath = null,
        infoDirectoryPath = null
    )

    @Test
    fun strictLocalOnly_retroArchWithoutCoresNeverAutoAssigns() {
        val inv = EmulatorInventorySnapshot(
            installedRetroArch = listOf(retroArch64Install()),
            detectedCores = emptyList(),
            installedStandalone = emptyList()
        )
        val resolved = SmartEmulatorResolver.resolveForConsole("gba", null, inv)
        assertEquals(ResolutionSource.UNASSIGNED, resolved.resolutionSource)
        assertFalse(resolved.isInstalled)
        assertNull(resolved.preset)
        assertEquals(0, inv.installedCountForConsole("gba"))
    }

    @Test
    fun expandedRetroArchSignals_detectSavesStatesHistoryCoreOptionsAndConfirmedCores() {
        val root = createTempDirectory("koreds_ra_signals_").toFile()
        try {
            File(root, "saves/mGBA").mkdirs()
            File(root, "states/Snes9x").mkdirs()
            File(root, "content_history.lpl").writeText(
                """
                {
                  "default_core_path": "/data/user/0/com.retroarch.aarch64/cores/gambatte_libretro_android.so",
                  "items": []
                }
                """.trimIndent()
            )
            File(root, "retroarch-core-options.cfg").writeText(
                """
                # Sample options
                pcsx_rearmed_frameskip = "0"
                """.trimIndent()
            )

            val variant = ConsoleCatalog.retroArchVariants.first { it.packageName == "com.retroarch.aarch64" }
            val result = EmulatorInventoryScanner.scanRetroArchDirectories(
                variant = variant,
                searchRoots = listOf(root),
                userConfirmedCores = setOf("nestopia_libretro_android.so")
            )
            val byFile = result.cores.associateBy { it.coreFileName }
            assertTrue("Expected saves/ mGBA core", "mgba_libretro_android.so" in byFile)
            assertTrue("Expected states/ Snes9x core", "snes9x_libretro_android.so" in byFile)
            assertTrue("Expected history Gambatte core", "gambatte_libretro_android.so" in byFile)
            assertTrue("Expected core options PCSX ReARMed core", "pcsx_rearmed_libretro_android.so" in byFile)
            val confirmed = byFile["nestopia_libretro_android.so"]
            assertNotNull("Expected user-confirmed Nestopia core", confirmed)
            assertTrue(confirmed!!.isUserConfirmed)

            // User-confirmed cores are ignored if RetroArch itself is not installed
            val noRaResult = EmulatorInventorySnapshot(
                installedRetroArch = emptyList(),
                detectedCores = emptyList(),
                installedStandalone = emptyList()
            )
            assertFalse(noRaResult.isCoreDetected("nestopia_libretro_android.so"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun manualRetroArchCoreOverride_requiresDetectedOrConfirmedCore() {
        val override = ConsoleOverrideEntity(
            consoleSlug = "gba",
            preferredPresetId = "ra_mgba",
            preferredRetroArchCore = "mgba_libretro_android.so",
            preferredRetroArchPackage = "com.retroarch.aarch64"
        )
        val withoutCore = EmulatorInventorySnapshot(
            installedRetroArch = listOf(retroArch64Install()),
            detectedCores = emptyList()
        )
        val unresolved = SmartEmulatorResolver.resolveForConsole("gba", override, withoutCore)
        assertFalse(unresolved.isInstalled)

        val root = createTempDirectory("koreds_ra_confirm_").toFile()
        try {
            val scan = EmulatorInventoryScanner.scanRetroArchDirectories(
                variant = retroArch64Install().variant,
                searchRoots = listOf(root),
                userConfirmedCores = setOf("mgba_libretro_android.so")
            )
            val withConfirmed = EmulatorInventorySnapshot(
                installedRetroArch = listOf(scan.install),
                detectedCores = scan.cores
            )
            val resolved = SmartEmulatorResolver.resolveForConsole("gba", override, withConfirmed)
            assertTrue(resolved.isInstalled)
            assertEquals("mgba_libretro_android.so", resolved.retroArchCoreName)
            assertEquals(1, withConfirmed.installedCountForConsole("gba"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun bundledObtainiumPack_parsesKeyAppsAndBuildsValidDeepLinks() {
        val pack = ObtainiumEmulationPackCatalog.parsePackJson(loadBundledPackJson())
        assertNotNull(pack)
        val snapshot = pack!!
        assertTrue(
            "Expected >= 30 curated emulators, got ${snapshot.emulatorApps.size}",
            snapshot.emulatorApps.size >= 30
        )

        val byName = snapshot.emulatorApps.associateBy { it.name }
        val expectedNames = listOf(
            "WatermelonDS",
            "Azahar",
            "Cemu (DS)",
            "Eden Duo",
            "RetroArch (AArch64)",
            "NetherSX2",
            "Vita3K",
            "ScummVM"
        )
        expectedNames.forEach { name ->
            assertTrue("Missing $name in bundled pack", name in byName)
        }
        assertEquals("com.retroarch.aarch64", byName["RetroArch (AArch64)"]?.packageName)
        val deepLink = byName["WatermelonDS"]!!.buildObtainiumDeepLink()
        assertTrue("Expected obtainium://app/ link, got $deepLink", deepLink.startsWith("obtainium://app/"))
        assertFalse("Expected spaces encoded as %20, not +", deepLink.contains("+"))
    }

    @Test
    fun consoleCatalog_hasAll28SystemsIncludingNewObtainiumSystems() {
        val slugs = ConsoleCatalog.supportedRomSystems.map { it.slug }.toSet()
        assertEquals(28, ConsoleCatalog.supportedRomSystems.size)
        val newSystems = setOf(
            "wiiu", "psvita", "ps3", "ps4", "xbox", "xbox360",
            "pico8", "scummvm", "flash", "kirikiri"
        )
        newSystems.forEach { slug ->
            assertTrue("Missing new console system $slug", slug in slugs)
        }
    }

    @Test
    fun recommendations_respectSystemPriorityDualScreenBoostAndLegacyExclusion() {
        val pack = ObtainiumEmulationPackCatalog.parsePackJson(loadBundledPackJson())!!
        val emptyInv = EmulatorInventorySnapshot()

        // Classic 2D & Arcade -> RetroArch cores first
        listOf("gba", "snes", "arcade").forEach { slug ->
            val plan = EmulatorRecommendationEngine.buildRecommendations(slug, emptyInv, pack, isDualScreenActive = false)
            assertTrue("Expected RA first for $slug", plan.preferRetroArchFirst)
            assertTrue(
                "Expected first orderedTopOption for $slug to be RetroArchCoreOption",
                plan.orderedTopOptions.firstOrNull() is com.example.data.launcher.RecommendedEmulatorOption.RetroArchCoreOption
            )
        }

        // 3D / dual-screen / modern -> Standalone Obtainium first
        listOf("nds", "3ds", "wiiu", "switch", "ps2", "n64").forEach { slug ->
            val plan = EmulatorRecommendationEngine.buildRecommendations(slug, emptyInv, pack, isDualScreenActive = false)
            assertFalse("Expected Standalone first for $slug", plan.preferRetroArchFirst)
            assertTrue(
                "Expected first orderedTopOption for $slug to be StandaloneObtainium",
                plan.orderedTopOptions.firstOrNull() is com.example.data.launcher.RecommendedEmulatorOption.StandaloneObtainium
            )
        }

        // Dual-screen boost in recommendations
        val ndsDual = EmulatorRecommendationEngine.buildRecommendations("nds", emptyInv, pack, isDualScreenActive = true)
        assertEquals("WatermelonDS", ndsDual.primaryStandalone?.entry?.name)
        assertTrue(ndsDual.primaryStandalone!!.isDualScreenRecommended)

        val wiiuDual = EmulatorRecommendationEngine.buildRecommendations("wiiu", emptyInv, pack, isDualScreenActive = true)
        assertEquals("Cemu (DS)", wiiuDual.primaryStandalone?.entry?.name)
        assertTrue(wiiuDual.primaryStandalone!!.isDualScreenRecommended)

        val n3dsDual = EmulatorRecommendationEngine.buildRecommendations("3ds", emptyInv, pack, isDualScreenActive = true)
        assertTrue(
            "Expected Azahar/Azahar RF first for 3DS dual-screen, got ${n3dsDual.primaryStandalone?.entry?.name}",
            n3dsDual.primaryStandalone?.entry?.name in setOf("Azahar", "Azahar RF")
        )
        assertTrue(n3dsDual.primaryStandalone!!.isDualScreenRecommended)

        val switchDual = EmulatorRecommendationEngine.buildRecommendations("switch", emptyInv, pack, isDualScreenActive = true)
        assertEquals("Eden Duo", switchDual.primaryStandalone?.entry?.name)
        assertTrue(switchDual.primaryStandalone!!.isDualScreenRecommended)

        // Dual-screen boost in SmartEmulatorResolver when both MelonDS and WatermelonDS are installed locally
        val melonPreset = ConsoleCatalog.allStandalonePresets.first { it.id == "melonds" }
        val watermelonPreset = ConsoleCatalog.allStandalonePresets.first { it.id == "watermelonds" }
        val bothNdsInv = EmulatorInventorySnapshot(
            installedStandalone = listOf(
                DetectedStandaloneEmulator(melonPreset, melonPreset.packageName, "melonDS"),
                DetectedStandaloneEmulator(watermelonPreset, watermelonPreset.packageName, "WatermelonDS")
            )
        )
        val singleChoice = SmartEmulatorResolver.resolveSmartAuto("nds", null, inventory = bothNdsInv, isDualScreenActive = false)
        assertEquals("melonds", singleChoice.preset?.id)
        val dualChoice = SmartEmulatorResolver.resolveSmartAuto("nds", null, inventory = bothNdsInv, isDualScreenActive = true)
        assertEquals("watermelonds", dualChoice.preset?.id)

        // Legacy Play Store apps are NEVER recommended when missing, yet auto-assigned when installed locally
        val legacyNames = listOf("DraStic", "Pizza Boy", "My Boy!", "Snes9x EX+", "Lime3DS", "Yuzu", "Sudachi")
        ConsoleCatalog.supportedRomSystems.forEach { sys ->
            val plan = EmulatorRecommendationEngine.buildRecommendations(sys.slug, emptyInv, pack, isDualScreenActive = true)
            plan.allStandaloneOptions.forEach { opt ->
                legacyNames.forEach { legacy ->
                    assertFalse(
                        "Legacy app $legacy must not be recommended for ${sys.slug}",
                        opt.entry.name.contains(legacy, ignoreCase = true)
                    )
                }
            }
        }

        val drasticPreset = ConsoleCatalog.allStandalonePresets.first { it.id == "drastic" }
        val drasticInv = EmulatorInventorySnapshot(
            installedStandalone = listOf(
                DetectedStandaloneEmulator(drasticPreset, drasticPreset.packageName, "DraStic")
            )
        )
        val legacyResolved = SmartEmulatorResolver.resolveForConsole("nds", null, drasticInv)
        assertTrue(legacyResolved.isInstalled)
        assertEquals("drastic", legacyResolved.preset?.id)
    }
}
