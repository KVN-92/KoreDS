package com.example

import com.example.core.storage.FullBackupCodec
import com.example.data.local.ConsoleBackdropStyle
import com.example.data.local.ConsoleSoundPack
import com.example.data.local.FaceButtonLayout
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.model.ConsoleCatalog
import com.example.ui.components.ConsoleHardwareSilhouette
import com.example.ui.components.silhouetteForConsoleSlug
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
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
}
