package com.example

import androidx.compose.ui.unit.dp
import com.example.data.local.GridDensity
import com.example.data.remote.GitHubUpdateClient
import com.example.model.ConsoleCatalog
import com.example.ui.adaptive.KoreWidthClass
import com.example.ui.adaptive.computeAdaptiveLayout
import com.example.util.TitleNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun titleNormalizer_cleansDumpTagsAndMatchesLibretroNoIntro() {
        val raw = "0434 - New Super Mario Bros (U)(Psyfer)[!].nds"
        val display = TitleNormalizer.displayTitleFromFileName(raw)
        assertEquals("New Super Mario Bros", display)

        val candidates = listOf(
            "Mario Kart DS (USA).png",
            "New Super Mario Bros. (Europe).png",
            "New Super Mario Bros. (USA).png",
            "Super Mario 64 DS (USA).png"
        )
        val best = TitleNormalizer.bestFuzzyMatch(display, candidates)
        assertEquals("New Super Mario Bros. (USA).png", best)
    }

    @Test
    fun consoleCatalog_mapsShortSlugsAndFiltersBios() {
        val nds = ConsoleCatalog.findByFolderOrRommSlug("nds")
        assertNotNull(nds)
        assertEquals("Nintendo - Nintendo DS", nds?.libretroSystemName)
        assertEquals(18, nds?.raConsoleId)
        assertTrue(nds?.isDualScreenNative == true)

        val ps2 = ConsoleCatalog.findByFolderOrRommSlug("playstation-2")
        assertEquals("ps2", ps2?.slug)

        assertTrue(ConsoleCatalog.isKnownBiosOrNonGameFile("scph5501.bin"))
        assertTrue(ConsoleCatalog.isKnownBiosOrNonGameFile("Pokemon_Platinum.sav"))
        assertFalse(ConsoleCatalog.isKnownBiosOrNonGameFile("Chrono Trigger (USA).nds"))
    }

    @Test
    fun githubUpdateClient_normalizesReposComparesPreReleasesAndValidatesAssetUrls() {
        val client = GitHubUpdateClient()
        assertEquals("myuser/KoreDS", client.normalizeRepoSlug("https://github.com/myuser/KoreDS/releases"))
        assertTrue(client.isValidRepoSlug("myuser/KoreDS"))
        assertFalse(client.isValidRepoSlug("not-a-valid-repo"))

        assertTrue(client.isReleaseNewer("v1.0-pre.4", "1.0"))
        assertTrue(client.isReleaseNewer("v1.0-pre.6", "v1.0-pre.4"))
        assertTrue(client.isReleaseNewer("v1.1.0", "v1.0-pre.9"))
        assertFalse(client.isReleaseNewer("v1.0-pre.4", "v1.0-pre.4"))

        assertTrue(client.isSafeGitHubUrl("https://github.com/myuser/KoreDS/releases/download/v1.0-pre.4/KoreDS.apk"))
        assertTrue(client.isSafeGitHubUrl("https://api.github.com/repos/myuser/KoreDS/releases/assets/12345"))
        assertTrue(client.isSafeAssetDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/KoreDS.apk"))
        assertFalse(client.isSafeGitHubUrl("http://evil.example.com/KoreDS.apk"))
        assertFalse(client.isSafeAssetDownloadUrl("http://github.com/myuser/KoreDS.apk"))

        assertEquals("KoreDS-v1.0-pre.4.apk", client.sanitizeApkFileName("../KoreDS-v1.0-pre.4.apk"))
    }

    @Test
    fun adaptiveLayout_scalesAcrossPhoneHandheldTabletAndAynThor() {
        // Portrait phone
        val phone = computeAdaptiveLayout(
            maxWidth = 390.dp,
            maxHeight = 844.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertEquals(KoreWidthClass.COMPACT, phone.widthClass)
        assertFalse(phone.useNavigationRail)
        assertFalse(phone.showSideDetailPane)
        assertTrue(phone.useCompactLocalToolbar)

        // Landscape Android handheld (Odin / Retroid)
        val handheld = computeAdaptiveLayout(
            maxWidth = 800.dp,
            maxHeight = 380.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertEquals(KoreWidthClass.MEDIUM, handheld.widthClass)
        assertTrue(handheld.isCompactHeight)
        assertTrue(handheld.useNavigationRail)
        assertFalse(handheld.showSideDetailPane)

        // Unfolded foldable / tablet (auto side-by-side detail pane)
        val tablet = computeAdaptiveLayout(
            maxWidth = 1024.dp,
            maxHeight = 768.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertEquals(KoreWidthClass.EXPANDED, tablet.widthClass)
        assertTrue(tablet.useNavigationRail)
        assertTrue(tablet.showSideDetailPane)
        assertTrue(tablet.useTwoColumnSettings)
        assertTrue(tablet.useTwoColumnRaGrid)

        // AYN Thor with physical secondary display active (no duplicate side pane)
        val aynThorDual = computeAdaptiveLayout(
            maxWidth = 960.dp,
            maxHeight = 540.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = true,
            splitSimulatorActive = false
        )
        assertTrue(aynThorDual.useNavigationRail)
        assertFalse(aynThorDual.showSideDetailPane)

        // Grid density progression
        val compact = computeAdaptiveLayout(800.dp, 420.dp, GridDensity.COMPACT, false, false)
        val spacious = computeAdaptiveLayout(800.dp, 420.dp, GridDensity.SPACIOUS, false, false)
        assertTrue(compact.consoleMinCellWidth < handheld.consoleMinCellWidth)
        assertTrue(handheld.consoleMinCellWidth < spacious.consoleMinCellWidth)
    }

    @Test
    fun playtimeTracker_accumulatesForegroundEventsAndFormatsCleanly() {
        val start = 1_000_000L
        val end = 1_000_000L + 90 * 60_000L // +90m window
        val events = listOf(
            com.example.system.UsageEventSample("org.melonds.android", 1, start + 1_000L),
            com.example.system.UsageEventSample("org.melonds.android", 2, start + 30 * 60_000L + 1_000L),
            com.example.system.UsageEventSample("com.other.app", 1, start + 31 * 60_000L),
            com.example.system.UsageEventSample("org.melonds.android", 1, start + 60 * 60_000L),
            com.example.system.UsageEventSample("org.melonds.android", 2, start + 75 * 60_000L)
        )
        val measured = com.example.system.PlaytimeTracker.computeDurationFromEvents(
            events = events,
            targetPackage = "org.melonds.android",
            startMs = start,
            endMs = end
        )
        assertEquals(45 * 60_000L, measured)

        assertEquals("", com.example.system.PlaytimeTracker.formatPlayTime(0L))
        assertEquals("< 1m", com.example.system.PlaytimeTracker.formatPlayTime(20_000L))
        assertEquals("45m", com.example.system.PlaytimeTracker.formatPlayTime(45 * 60_000L))
        assertEquals("2h", com.example.system.PlaytimeTracker.formatPlayTime(120 * 60_000L))
        assertEquals("3h 15m", com.example.system.PlaytimeTracker.formatPlayTime((195 * 60_000L)))
    }

    @Test
    fun dualScreenAndPermissionState_validateCoreRules() {
        assertTrue(com.example.ui.dualscreen.DualScreenController.isDualScreenConsole("nds"))
        assertTrue(com.example.ui.dualscreen.DualScreenController.isDualScreenConsole("3ds"))
        assertTrue(com.example.ui.dualscreen.DualScreenController.isDualScreenConsole("wiiu"))
        assertFalse(com.example.ui.dualscreen.DualScreenController.isDualScreenConsole("gba"))
        assertFalse(com.example.ui.dualscreen.DualScreenController.isDualScreenConsole("ps2"))
        assertFalse(com.example.ui.dualscreen.DualScreenController.isDualScreenConsole("android"))

        val partial = com.example.system.SystemPermissionState(
            isDefaultHome = true,
            hasAllFilesAccess = true,
            hasUsageStatsAccess = true,
            canDrawOverlays = true,
            hasRecordAudioPermission = true
        )
        assertEquals(12, partial.totalCount)
        assertEquals(5, partial.grantedCount)
    }

    @Test
    fun displayModeAndRefreshRateController_enforceDefaultsAndCleanModeSelection() {
        val defaults = com.example.data.local.UserSettings(
            rootRomsPath = "/storage/emulated/0/ROMs",
            buttonLayout = com.example.data.local.FaceButtonLayout.NINTENDO,
            focusHapticsEnabled = true,
            rommBaseUrl = "",
            rommAuthMode = com.example.data.local.RommAuthMode.OAUTH,
            rommUsername = "",
            rommAccessToken = "",
            rommApiToken = "",
            raUsername = "",
            raApiKey = ""
        )
        assertEquals(com.example.data.local.DisplayMode.AUTO, defaults.displayMode)
        assertEquals(com.example.system.AppRefreshRate.HZ_60, defaults.appRefreshRate)
        assertFalse(defaults.swapPrimaryAndSecondaryScreens)

        // AUTO follows hardware secondary display presence
        assertFalse(defaults.isDualScreenModeActive(hardwareSecondaryConnected = false))
        assertTrue(defaults.isDualScreenModeActive(hardwareSecondaryConnected = true))

        // SINGLE_SCREEN forces single-screen even when dual hardware is attached
        val forcedSingle = defaults.copy(displayMode = com.example.data.local.DisplayMode.SINGLE_SCREEN)
        assertFalse(forcedSingle.isDualScreenModeActive(hardwareSecondaryConnected = false))
        assertFalse(forcedSingle.isDualScreenModeActive(hardwareSecondaryConnected = true))

        // DUAL_SCREEN enables dual-screen on both hardware and single-screen devices
        val forcedDual = defaults.copy(displayMode = com.example.data.local.DisplayMode.DUAL_SCREEN)
        assertTrue(forcedDual.isDualScreenModeActive(hardwareSecondaryConnected = false))
        assertTrue(forcedDual.isDualScreenModeActive(hardwareSecondaryConnected = true))

        // Refresh rate mode selection on a 60Hz + 120Hz panel (AYN Thor top AMOLED)
        val thorPanelModes = listOf(
            com.example.system.DisplayModeCandidate(modeId = 1, physicalWidth = 1080, physicalHeight = 1920, refreshRate = 60f),
            com.example.system.DisplayModeCandidate(modeId = 2, physicalWidth = 1080, physicalHeight = 1920, refreshRate = 120f)
        )
        assertEquals(
            1,
            com.example.system.RefreshRateController.selectBestDisplayModeId(
                modes = thorPanelModes,
                currentWidth = 1080,
                currentHeight = 1920,
                targetHz = com.example.system.AppRefreshRate.HZ_30.hz
            )
        )
        assertEquals(
            1,
            com.example.system.RefreshRateController.selectBestDisplayModeId(
                modes = thorPanelModes,
                currentWidth = 1080,
                currentHeight = 1920,
                targetHz = com.example.system.AppRefreshRate.HZ_60.hz
            )
        )
        assertEquals(
            2,
            com.example.system.RefreshRateController.selectBestDisplayModeId(
                modes = thorPanelModes,
                currentWidth = 1080,
                currentHeight = 1920,
                targetHz = com.example.system.AppRefreshRate.HZ_120.hz
            )
        )

        // Panel with native 30Hz LTPO mode picks 30Hz cleanly
        val ltpoModes = listOf(
            com.example.system.DisplayModeCandidate(modeId = 10, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 30f),
            com.example.system.DisplayModeCandidate(modeId = 11, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 60f),
            com.example.system.DisplayModeCandidate(modeId = 12, physicalWidth = 1080, physicalHeight = 2400, refreshRate = 120f)
        )
        assertEquals(
            10,
            com.example.system.RefreshRateController.selectBestDisplayModeId(
                modes = ltpoModes,
                currentWidth = 1080,
                currentHeight = 2400,
                targetHz = com.example.system.AppRefreshRate.HZ_30.hz
            )
        )

        // 60Hz-only panel caps cleanly at 60Hz when user selects 120Hz
        val sixtyOnlyModes = listOf(
            com.example.system.DisplayModeCandidate(modeId = 21, physicalWidth = 1080, physicalHeight = 1920, refreshRate = 60f)
        )
        assertEquals(
            21,
            com.example.system.RefreshRateController.selectBestDisplayModeId(
                modes = sixtyOnlyModes,
                currentWidth = 1080,
                currentHeight = 1920,
                targetHz = com.example.system.AppRefreshRate.HZ_120.hz
            )
        )
    }

    @Test
    fun companionTelemetryControllerCatalogAndRommMetadata_behaveDeterministically() {
        // HardwareTelemetrySnapshot storage fraction calculation
        val emptyStorage = com.example.system.HardwareTelemetrySnapshot(
            storageTotalBytes = 0L,
            storageFreeBytes = 0L
        )
        assertEquals(0f, emptyStorage.storageUsedFraction, 0.0001f)

        val partialStorage = com.example.system.HardwareTelemetrySnapshot(
            storageTotalBytes = 100_000L,
            storageFreeBytes = 25_000L
        )
        assertEquals(0.75f, partialStorage.storageUsedFraction, 0.0001f)

        // ControllerKeyCatalog face labels follow Nintendo vs Xbox preference and filter non-gamepad keys
        assertTrue(com.example.system.ControllerKeyCatalog.isTestableGamepadKey(android.view.KeyEvent.KEYCODE_BUTTON_A))
        assertTrue(com.example.system.ControllerKeyCatalog.isTestableGamepadKey(android.view.KeyEvent.KEYCODE_BUTTON_L1))
        assertTrue(com.example.system.ControllerKeyCatalog.isTestableGamepadKey(android.view.KeyEvent.KEYCODE_DPAD_UP))
        assertFalse(com.example.system.ControllerKeyCatalog.isTestableGamepadKey(android.view.KeyEvent.KEYCODE_VOLUME_UP))

        assertEquals(
            "B (Bottom • Back)",
            com.example.system.ControllerKeyCatalog.labelForKey(
                android.view.KeyEvent.KEYCODE_BUTTON_A,
                com.example.data.local.FaceButtonLayout.NINTENDO
            )
        )
        assertEquals(
            "A (Bottom • Confirm)",
            com.example.system.ControllerKeyCatalog.labelForKey(
                android.view.KeyEvent.KEYCODE_BUTTON_A,
                com.example.data.local.FaceButtonLayout.XBOX
            )
        )

        // RommRomItem carries optional rich metadata with safe empty defaults
        val rom = com.example.data.remote.RommRomItem(
            id = 42,
            name = "Chrono Trigger",
            fileName = "Chrono Trigger (USA).nds",
            platformId = 18,
            platformSlug = "nds",
            mappedLocalSlug = "nds",
            fileSizeBytes = 67_108_864L,
            coverUrl = "https://romm.local/covers/42.png",
            summary = "Time-traveling RPG classic.",
            genres = listOf("RPG", "Adventure"),
            releaseYear = "2008",
            regions = listOf("USA"),
            screenshotUrls = listOf("https://romm.local/screens/42_1.png")
        )
        assertEquals("Time-traveling RPG classic.", rom.summary)
        assertEquals("2008", rom.releaseYear)
        assertEquals(listOf("RPG", "Adventure"), rom.genres)
        assertEquals(1, rom.screenshotUrls.size)
    }
}

