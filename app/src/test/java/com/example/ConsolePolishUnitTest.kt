package com.example

import com.example.core.storage.FullBackupCodec
import com.example.data.local.ConsoleBackdropStyle
import com.example.data.local.ConsoleSoundPack
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.AndroidAppIconLoader
import com.example.feature.androidapps.AndroidAppsFocusState
import com.example.feature.androidapps.AndroidAppsGridMath
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.ui.components.ConsoleHardwareSilhouette
import com.example.ui.components.KoreGridArchetype
import com.example.ui.components.KorePagedGridMath
import com.example.ui.components.computeScalablePagedGridSpec
import com.example.ui.components.silhouetteForConsoleSlug
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsolePolishUnitTest {

    private fun sampleSettings(
        uiSoundsEnabled: Boolean = true,
        consoleBackdropStyle: ConsoleBackdropStyle = ConsoleBackdropStyle.SILK_WAVES,
        consoleSoundPack: ConsoleSoundPack = ConsoleSoundPack.TACTILE_CONSOLE
    ) = UserSettings(
        rootRomsPath = "/storage/emulated/0/KoreDS/ROMs",
        buttonLayout = FaceButtonLayout.NINTENDO,
        focusHapticsEnabled = true,
        rommBaseUrl = "",
        rommAuthMode = RommAuthMode.OAUTH,
        rommUsername = "",
        rommAccessToken = "",
        rommApiToken = "",
        raUsername = "",
        raApiKey = "",
        uiSoundsEnabled = uiSoundsEnabled,
        consoleBackdropStyle = consoleBackdropStyle,
        consoleSoundPack = consoleSoundPack
    )

    @Test
    fun silhouetteMapping_coversAllRomConsolesAndroidAndUnknownFallback() {
        val romSystems = ConsoleCatalog.systems.filter { it.slug != "android" }
        assertTrue("Expected 28 ROM systems, found ${romSystems.size}", romSystems.size == 28)

        romSystems.forEach { system ->
            val silhouette = silhouetteForConsoleSlug(system.slug)
            assertNotEquals(
                "Console slug '${system.slug}' should map to bespoke hardware art",
                ConsoleHardwareSilhouette.GENERIC,
                silhouette
            )
        }

        assertEquals(ConsoleHardwareSilhouette.ANDROID, silhouetteForConsoleSlug("android"))
        assertEquals(ConsoleHardwareSilhouette.GENERIC, silhouetteForConsoleSlug("unknown_system_xyz"))
    }

    @Test
    fun userSettings_defaultsAndEffectiveSoundPack() {
        val defaults = sampleSettings()
        assertEquals(ConsoleBackdropStyle.SILK_WAVES, defaults.consoleBackdropStyle)
        assertEquals(ConsoleSoundPack.TACTILE_CONSOLE, defaults.consoleSoundPack)
        assertEquals(ConsoleSoundPack.TACTILE_CONSOLE, defaults.effectiveSoundPack)

        val muted = sampleSettings(uiSoundsEnabled = false, consoleSoundPack = ConsoleSoundPack.CLASSIC_CHIME)
        assertEquals(ConsoleSoundPack.OFF, muted.effectiveSoundPack)

        val classic = sampleSettings(uiSoundsEnabled = true, consoleSoundPack = ConsoleSoundPack.CLASSIC_CHIME)
        assertEquals(ConsoleSoundPack.CLASSIC_CHIME, classic.effectiveSoundPack)

        val explicitOff = sampleSettings(uiSoundsEnabled = true, consoleSoundPack = ConsoleSoundPack.OFF)
        assertEquals(ConsoleSoundPack.OFF, explicitOff.effectiveSoundPack)
    }

    @Test
    fun fullBackupCodec_roundTripsBackdropStyleAndSoundPackAndHandlesLegacyJson() {
        val custom = sampleSettings(
            consoleBackdropStyle = ConsoleBackdropStyle.DOT_MATRIX,
            consoleSoundPack = ConsoleSoundPack.CLASSIC_CHIME
        )
        val json = FullBackupCodec.serialize(
            settings = custom,
            consoleOverrides = emptyList(),
            games = emptyList(),
            collections = emptyList(),
            collectionRefs = emptyList(),
            companionProfiles = emptyList(),
            exportedAtMs = 1_700_000_000_000L
        )
        val restored = FullBackupCodec.deserialize(json)
        assertEquals(ConsoleBackdropStyle.DOT_MATRIX.name, restored.settings.consoleBackdropStyle)
        assertEquals(ConsoleSoundPack.CLASSIC_CHIME.name, restored.settings.consoleSoundPack)

        val legacyJson = """
            {
              "schemaVersion": 2,
              "exportedAtMs": 1700000000000,
              "settings": {
                "displayMode": "AUTO",
                "swapPrimaryAndSecondaryScreens": false,
                "buttonLayout": "NINTENDO",
                "uiSoundsEnabled": true
              }
            }
        """.trimIndent()
        val legacyRestored = FullBackupCodec.deserialize(legacyJson)
        assertEquals(ConsoleBackdropStyle.SILK_WAVES.name, legacyRestored.settings.consoleBackdropStyle)
        assertEquals(ConsoleSoundPack.TACTILE_CONSOLE.name, legacyRestored.settings.consoleSoundPack)
    }

    @Test
    fun uiSoundEngine_synthesizesDistinctWaveformsAndEmptyForOff() {
        val activePacks = ConsoleSoundPack.entries.filter { it != ConsoleSoundPack.OFF }
        activePacks.forEach { pack ->
            UiSoundEffect.entries.forEach { effect ->
                val pcm = UiSoundEngine.synthesizeForTest(pack, effect)
                assertTrue(
                    "Expected non-empty PCM buffer for pack=$pack effect=$effect",
                    pcm.isNotEmpty()
                )
            }
        }

        UiSoundEffect.entries.forEach { effect ->
            val pcm = UiSoundEngine.synthesizeForTest(ConsoleSoundPack.OFF, effect)
            assertTrue("Expected empty PCM buffer for OFF effect=$effect", pcm.isEmpty())
        }

        listOf(UiSoundEffect.CONFIRM, UiSoundEffect.GAME_LAUNCH).forEach { effect ->
            val tactile = UiSoundEngine.synthesizeForTest(ConsoleSoundPack.TACTILE_CONSOLE, effect)
            val classic = UiSoundEngine.synthesizeForTest(ConsoleSoundPack.CLASSIC_CHIME, effect)
            val minimal = UiSoundEngine.synthesizeForTest(ConsoleSoundPack.CRISP_MINIMAL, effect)

            assertFalse("TACTILE and CLASSIC should differ for $effect", tactile.contentEquals(classic))
            assertFalse("TACTILE and MINIMAL should differ for $effect", tactile.contentEquals(minimal))
            assertFalse("CLASSIC and MINIMAL should differ for $effect", classic.contentEquals(minimal))
        }
    }

    @Test
    fun iconBounds_centersNonSquareAndFillsSquareOrIntrinsiclessIcons() {
        // Square
        assertEquals(
            AndroidAppIconLoader.IconBounds(0, 0, 128, 128),
            AndroidAppIconLoader.computeCenteredIconBounds(256, 256, 128)
        )
        // Wide rectangular (2:1)
        assertEquals(
            AndroidAppIconLoader.IconBounds(0, 32, 128, 96),
            AndroidAppIconLoader.computeCenteredIconBounds(200, 100, 128)
        )
        // Tall rectangular (1:2)
        assertEquals(
            AndroidAppIconLoader.IconBounds(32, 0, 96, 128),
            AndroidAppIconLoader.computeCenteredIconBounds(100, 200, 128)
        )
        // Zero / negative intrinsic dimensions (e.g. AdaptiveIconDrawable / vector without fixed bounds)
        assertEquals(
            AndroidAppIconLoader.IconBounds(0, 0, 128, 128),
            AndroidAppIconLoader.computeCenteredIconBounds(-1, -1, 128)
        )
        assertEquals(
            AndroidAppIconLoader.IconBounds(0, 0, 128, 128),
            AndroidAppIconLoader.computeCenteredIconBounds(0, 64, 128)
        )
    }

    @Test
    fun scalablePagedGridSpec_matchesThorBaselinesCapsLargeScreensAndFitsAllViewports() {
        // Cozy AYN Thor 16:9 baselines
        val thorConsoles = computeScalablePagedGridSpec(936.dp, 484.dp, KoreGridArchetype.CONSOLE_CARD, GridDensity.COZY)
        assertEquals(4, thorConsoles.columns)
        assertEquals(3, thorConsoles.rows)

        val thorGames = computeScalablePagedGridSpec(936.dp, 440.dp, KoreGridArchetype.GAME_POSTER, GridDensity.COZY)
        assertEquals(5, thorGames.columns)
        assertEquals(2, thorGames.rows)

        val thorApps = computeScalablePagedGridSpec(870.dp, 410.dp, KoreGridArchetype.APP_TILE, GridDensity.COZY)
        assertEquals(6, thorApps.columns)
        assertEquals(3, thorApps.rows)

        // Large tablet / monitor upper caps + graceful centering (no pancake stretching)
        val bigConsoles = computeScalablePagedGridSpec(1400.dp, 840.dp, KoreGridArchetype.CONSOLE_CARD, GridDensity.COZY)
        assertTrue(bigConsoles.columns <= 5 && bigConsoles.rows <= 3)
        assertTrue(bigConsoles.stageWidth < 1400.dp - bigConsoles.horizontalPadding * 2)

        val bigGames = computeScalablePagedGridSpec(1400.dp, 840.dp, KoreGridArchetype.GAME_POSTER, GridDensity.COZY)
        assertTrue(bigGames.columns <= 6 && bigGames.rows <= 3)
        assertTrue(bigGames.stageWidth < 1400.dp - bigGames.horizontalPadding * 2)

        val bigApps = computeScalablePagedGridSpec(1400.dp, 840.dp, KoreGridArchetype.APP_TILE, GridDensity.COZY)
        assertTrue(bigApps.columns <= 7 && bigApps.rows <= 4)
        assertTrue(bigApps.stageWidth < 1400.dp - bigApps.horizontalPadding * 2)

        // Zero-cutoff invariant across phone, swapped 31:27, 16:9 handheld, and 14" monitor
        val viewports = listOf(
            380.dp to 680.dp,
            596.dp to 484.dp,
            850.dp to 420.dp,
            1600.dp to 900.dp
        )
        for ((w, h) in viewports) {
            for (archetype in KoreGridArchetype.entries) {
                for (density in GridDensity.entries) {
                    val spec = computeScalablePagedGridSpec(w, h, archetype, density)
                    assertTrue(
                        "Stage height ${spec.stageHeight} overflowed $w×$h ($archetype/$density)",
                        spec.stageHeight <= h - spec.verticalPadding * 2
                    )
                    assertTrue(
                        "Stage width ${spec.stageWidth} overflowed $w×$h ($archetype/$density)",
                        spec.stageWidth <= w - spec.horizontalPadding * 2
                    )
                }
            }
        }
    }

    @Test
    fun pagedGridMath_preservesColumnsAcrossVerticalPagesAndLocksHorizontalEdges() {
        // 5x2 grid (10/page) with 23 items -> pages: 0..9, 10..19, 20..22
        assertEquals(3, KorePagedGridMath.pageCount(23, 10))
        // Row-locked Left/Right
        assertEquals(0, KorePagedGridMath.moveVerticalPagedFocus(0, 23, 5, 2, GridNavEvent.MOVE_LEFT))
        assertEquals(4, KorePagedGridMath.moveVerticalPagedFocus(4, 23, 5, 2, GridNavEvent.MOVE_RIGHT))
        // Down from bottom row col 3 (index 8) -> Page 1 row 0 col 3 (index 13)
        assertEquals(13, KorePagedGridMath.moveVerticalPagedFocus(8, 23, 5, 2, GridNavEvent.MOVE_DOWN))
        // Up from Page 1 row 0 col 3 (index 13) -> Page 0 bottom row col 3 (index 8)
        assertEquals(8, KorePagedGridMath.moveVerticalPagedFocus(13, 23, 5, 2, GridNavEvent.MOVE_UP))
        // Down from Page 1 bottom row col 4 (index 19) -> clamps to partial last page item (index 22)
        assertEquals(22, KorePagedGridMath.moveVerticalPagedFocus(19, 23, 5, 2, GridNavEvent.MOVE_DOWN))
        // PAGE_DOWN / PAGE_UP preserve slot and clamp safely
        assertEquals(12, KorePagedGridMath.moveVerticalPagedFocus(2, 23, 5, 2, GridNavEvent.PAGE_DOWN))
        assertEquals(22, KorePagedGridMath.moveVerticalPagedFocus(14, 23, 5, 2, GridNavEvent.PAGE_DOWN))
        assertEquals(4, KorePagedGridMath.moveVerticalPagedFocus(14, 23, 5, 2, GridNavEvent.PAGE_UP))
    }

    @Test
    fun androidAppsGridMath_supportsAdaptiveColumnsLetterStartsAndPagedFlip() {
        val apps = (0 until 15).map { i ->
            val prefix = if (i < 8) "Alpha" else "Beta"
            InstalledAppInfo(packageName = "pkg.$i", label = "$prefix ${i + 1}")
        }
        val sections = AndroidAppsGridMath.buildSections(apps)
        val letterStarts = AndroidAppsGridMath.letterStartMap(sections)
        assertEquals(mapOf(0 to 'A', 8 to 'B'), letterStarts)

        // Adaptive 4x3 grid (12/page): col 3 on row 0 enters rail
        val enterRail = AndroidAppsGridMath.moveGridFocus(
            state = AndroidAppsFocusState(appIndex = 3, isOnRail = false, railLetter = 'A'),
            sections = sections,
            event = GridNavEvent.MOVE_RIGHT,
            columns = 4,
            rows = 3
        )
        assertTrue(enterRail.isOnRail)
        assertEquals('A', enterRail.railLetter)

        // Down from bottom row col 2 (index 10) flips to Page 1 col 2 (index 14) on letter B
        val pageFlip = AndroidAppsGridMath.moveGridFocus(
            state = AndroidAppsFocusState(appIndex = 10, isOnRail = false, railLetter = 'B'),
            sections = sections,
            event = GridNavEvent.MOVE_DOWN,
            columns = 4,
            rows = 3
        )
        assertFalse(pageFlip.isOnRail)
        assertEquals(14, pageFlip.appIndex)
        assertEquals('B', pageFlip.railLetter)
    }
}
