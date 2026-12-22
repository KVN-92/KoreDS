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

        assertEquals(
            "17:D8:C9:4C",
            GitHubUpdateClient.shortCertFingerprint("17:d8:c9:4c:44:bd:5e:f6:c3:68:48:e1")
        )

        val compatible = GitHubUpdateClient.evaluateArchiveCompatibility(
            installedPackageName = "com.aistudio.koreds.xqvpmz",
            installedVersionCode = 100L,
            installedCertFingerprints = setOf("17:D8:C9:4C:AA:BB"),
            archivePackageName = "com.aistudio.koreds.xqvpmz",
            archiveVersionName = "1.0-pre.8",
            archiveVersionCode = 65_000_801L,
            archiveCertFingerprints = setOf("17:D8:C9:4C:AA:BB")
        )
        assertTrue(compatible is com.example.data.remote.ApkInstallPreflight.Compatible)

        val mismatchedCert = GitHubUpdateClient.evaluateArchiveCompatibility(
            installedPackageName = "com.aistudio.koreds.xqvpmz",
            installedVersionCode = 1L,
            installedCertFingerprints = setOf("AA:BB:CC:DD:EE:FF"),
            archivePackageName = "com.aistudio.koreds.xqvpmz",
            archiveVersionName = "1.0-pre.8",
            archiveVersionCode = 65_000_801L,
            archiveCertFingerprints = setOf("17:D8:C9:4C:11:22")
        )
        assertTrue(mismatchedCert is com.example.data.remote.ApkInstallPreflight.SignatureMismatch)
        val mismatchMsg = (mismatchedCert as com.example.data.remote.ApkInstallPreflight.SignatureMismatch).message
        assertTrue(mismatchMsg.contains("AA:BB:CC:DD"))
        assertTrue(mismatchMsg.contains("17:D8:C9:4C"))
        assertTrue(mismatchMsg.contains("KORE_SIGNING_SECRET"))

        val downgraded = GitHubUpdateClient.evaluateArchiveCompatibility(
            installedPackageName = "com.aistudio.koreds.xqvpmz",
            installedVersionCode = 65_000_901L,
            installedCertFingerprints = setOf("17:D8:C9:4C"),
            archivePackageName = "com.aistudio.koreds.xqvpmz",
            archiveVersionName = "1.0-pre.2",
            archiveVersionCode = 59_200_000L,
            archiveCertFingerprints = setOf("17:D8:C9:4C")
        )
        assertTrue(downgraded is com.example.data.remote.ApkInstallPreflight.InvalidOrIncompatible)
    }

    @Test
    fun adaptiveLayout_scalesAcrossPhoneHandheldTabletAndAynThor() {
        // Portrait phone -> auto-activates Portrait AYN Thor Simulator
        val phone = computeAdaptiveLayout(
            maxWidth = 390.dp,
            maxHeight = 844.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertEquals(KoreWidthClass.COMPACT, phone.widthClass)
        assertTrue(phone.isPortraitThorSimulator)
        assertEquals(390.dp, phone.windowWidth)
        assertTrue(phone.useCompactLocalToolbar)

        // Square split-screen Android multi-window (< 1.35:1 aspect) -> stays standard single-screen
        val squareSplitWindow = computeAdaptiveLayout(
            maxWidth = 420.dp,
            maxHeight = 480.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertFalse(squareSplitWindow.isPortraitThorSimulator)

        // Portrait tablet (>= 600dp wide) -> full-width KoreDS, NOT Portrait Thor Simulator
        val portraitTablet = computeAdaptiveLayout(
            maxWidth = 768.dp,
            maxHeight = 1024.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertEquals(KoreWidthClass.MEDIUM, portraitTablet.widthClass)
        assertFalse(portraitTablet.isPortraitThorSimulator)
        assertEquals(768.dp, portraitTablet.windowWidth)

        // Landscape Android handheld (Odin / Retroid) -> 100% full-width primary deck
        val handheld = computeAdaptiveLayout(
            maxWidth = 800.dp,
            maxHeight = 380.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertEquals(KoreWidthClass.MEDIUM, handheld.widthClass)
        assertTrue(handheld.isCompactHeight)
        assertFalse(handheld.isPortraitThorSimulator)
        assertEquals(800.dp, handheld.windowWidth)

        // Unfolded foldable / tablet -> full 1024dp width with no automatic side pane
        val tablet = computeAdaptiveLayout(
            maxWidth = 1024.dp,
            maxHeight = 768.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = false,
            splitSimulatorActive = false
        )
        assertEquals(KoreWidthClass.EXPANDED, tablet.widthClass)
        assertFalse(tablet.isPortraitThorSimulator)
        assertEquals(1024.dp, tablet.windowWidth)
        assertTrue(tablet.useTwoColumnSettings)
        assertTrue(tablet.useTwoColumnRaGrid)

        // AYN Thor with physical secondary display active
        val aynThorDual = computeAdaptiveLayout(
            maxWidth = 960.dp,
            maxHeight = 540.dp,
            gridDensity = GridDensity.COZY,
            hardwareSecondaryConnected = true,
            splitSimulatorActive = false
        )
        assertFalse(aynThorDual.isPortraitThorSimulator)
        assertEquals(960.dp, aynThorDual.windowWidth)

        // Grid density progression
        val compact = computeAdaptiveLayout(800.dp, 420.dp, GridDensity.COMPACT, false, false)
        val spacious = computeAdaptiveLayout(800.dp, 420.dp, GridDensity.SPACIOUS, false, false)
        assertTrue(compact.consoleMinCellWidth < handheld.consoleMinCellWidth)
        assertTrue(handheld.consoleMinCellWidth < spacious.consoleMinCellWidth)
    }

    @Test
    fun virtualThorGeometry_clampsAnalogStickAndResolvesThumbSlideDpad() {
        val center = com.example.feature.thor.VirtualThorGeometry.computeStickVector(0f, 0f, 100f)
        assertEquals(0f, center.first, 0.001f)
        assertEquals(0f, center.second, 0.001f)

        val clampedRight = com.example.feature.thor.VirtualThorGeometry.computeStickVector(250f, 0f, 100f)
        assertEquals(1f, clampedRight.first, 0.001f)
        assertEquals(0f, clampedRight.second, 0.001f)

        val halfDown = com.example.feature.thor.VirtualThorGeometry.computeStickVector(0f, 50f, 100f)
        assertEquals(0f, halfDown.first, 0.001f)
        assertEquals(0.5f, halfDown.second, 0.001f)

        assertEquals(
            null,
            com.example.feature.thor.VirtualThorGeometry.computeDpadDirection(4f, 3f, deadzoneRadiusPx = 12f)
        )
        assertEquals(
            com.example.feature.shell.NavDirection.RIGHT,
            com.example.feature.thor.VirtualThorGeometry.computeDpadDirection(40f, 10f, deadzoneRadiusPx = 12f)
        )
        assertEquals(
            com.example.feature.shell.NavDirection.LEFT,
            com.example.feature.thor.VirtualThorGeometry.computeDpadDirection(-42f, -6f, deadzoneRadiusPx = 12f)
        )
        assertEquals(
            com.example.feature.shell.NavDirection.UP,
            com.example.feature.thor.VirtualThorGeometry.computeDpadDirection(8f, -38f, deadzoneRadiusPx = 12f)
        )
        assertEquals(
            com.example.feature.shell.NavDirection.DOWN,
            com.example.feature.thor.VirtualThorGeometry.computeDpadDirection(-5f, 44f, deadzoneRadiusPx = 12f)
        )
    }

    @Test
    fun virtualThorGeometry_enforcesExact16By9TopAndFullWidth31By27CompanionAtStockTextScale() {
        val geom = com.example.feature.thor.VirtualThorGeometry
        assertTrue(geom.isPortraitThorRigEligible(390.dp, 844.dp, physicalHardwareSecondaryConnected = false))
        assertFalse(geom.isPortraitThorRigEligible(420.dp, 480.dp, physicalHardwareSecondaryConnected = false))
        assertFalse(geom.isPortraitThorRigEligible(768.dp, 1024.dp, physicalHardwareSecondaryConnected = false))
        assertFalse(geom.isPortraitThorRigEligible(390.dp, 844.dp, physicalHardwareSecondaryConnected = true))

        // Standard 20:9 phone -> both screens span 100% width with exact 16:9 and 31:27 ratios
        val tallPhone = geom.computePortraitRigMetrics(
            availableWidth = 390.dp,
            availableHeight = 844.dp,
            isImeVisible = false
        )
        assertEquals(390f, tallPhone.frameWidth.value, 0.01f)
        assertEquals(390f * 9f / 16f, tallPhone.topScreenHeight.value, 0.01f)
        assertEquals(390f * 27f / 31f, tallPhone.companionScreenHeight.value, 0.01f)
        assertTrue(tallPhone.controllerDeckHeight >= geom.MIN_CONTROLLER_DECK_HEIGHT)
        val totalTallHeight = tallPhone.topScreenHeight +
            tallPhone.hingeHeight +
            tallPhone.companionScreenHeight +
            tallPhone.deckDividerHeight +
            tallPhone.controllerDeckHeight
        assertEquals(844f, totalTallHeight.value, 0.02f)

        // Short portrait window -> scales width down proportionally without distorting 16:9 or 31:27
        val shortPortrait = geom.computePortraitRigMetrics(
            availableWidth = 380.dp,
            availableHeight = 620.dp,
            isImeVisible = false
        )
        assertTrue(shortPortrait.frameWidth < 380.dp)
        assertEquals(9f / 16f, shortPortrait.topScreenHeight.value / shortPortrait.frameWidth.value, 0.002f)
        assertEquals(27f / 31f, shortPortrait.companionScreenHeight.value / shortPortrait.frameWidth.value, 0.002f)
        assertTrue(shortPortrait.controllerDeckHeight >= geom.MIN_CONTROLLER_DECK_HEIGHT)

        // IME keyboard open -> hides controller deck and preserves exact unwarped 16:9 & 31:27 shapes
        val imeOpen = geom.computePortraitRigMetrics(
            availableWidth = 390.dp,
            availableHeight = 460.dp,
            isImeVisible = true
        )
        assertEquals(0f, imeOpen.controllerDeckHeight.value, 0.001f)
        assertEquals(390f * 9f / 16f, imeOpen.topScreenHeight.value, 0.01f)
        assertEquals(390f * 27f / 31f, imeOpen.companionScreenHeight.value, 0.01f)

        // Camera-zoomed densities lock fontScale = 1f and map to real 960dp / 620dp Thor widths
        val topDensity = geom.topScreenDensity(frameWidthPx = 1080f)
        val companionDensity = geom.companionScreenDensity(frameWidthPx = 1080f)
        assertEquals(1f, topDensity.fontScale, 0.0001f)
        assertEquals(1f, companionDensity.fontScale, 0.0001f)
        assertEquals(960f, 1080f / topDensity.density, 0.01f)
        assertEquals(620f, 1080f / companionDensity.density, 0.01f)
    }

    @Test
    fun virtualThorControlMetrics_scalesControlsTwentyPercentLargerWithoutOverlapOrOverflow() {
        val geom = com.example.feature.thor.VirtualThorGeometry

        // Standard 20:9 phone bottom deck (~411 x 248dp): ~20% bigger than legacy baseline (34dp caps, 84dp dpad, 74dp sticks, 52x30 triggers, 62x26 select/start, 44dp AYN)
        val standard = geom.computeControlMetrics(deckWidth = 411.dp, deckHeight = 248.dp)
        assertTrue("Face caps should grow ~20% (>= 40dp)", standard.faceButtonVisualSize >= 40.dp)
        assertTrue("Vita D-pad should grow ~20% (>= 98dp)", standard.dpadSize >= 98.dp)
        assertTrue("Hall sticks should grow ~20% (>= 85dp)", standard.stickSize >= 85.dp)
        assertTrue("L2/R2 triggers should grow ~20% (>= 60x35dp)", standard.triggerWidth >= 60.dp && standard.shoulderHeight >= 35.dp)
        assertTrue("SELECT/START pills should grow ~20% (>= 72x31dp)", standard.utilityPillWidth >= 72.dp && standard.utilityPillHeight >= 31.dp)
        assertTrue("AYN center button should grow ~20% (>= 51dp)", standard.aynButtonSize >= 51.dp)

        // Verify zero vertical overflow or diagonal face-cap collision across all deck sizes
        val viewports = listOf(
            350.dp to 188.dp,
            360.dp to 212.dp,
            390.dp to 236.dp,
            411.dp to 248.dp,
            411.dp to 292.dp
        )
        for ((w, h) in viewports) {
            val m = geom.computeControlMetrics(deckWidth = w, deckHeight = h)
            val bodyHeight = h - 48.dp - (m.deckVerticalPadding * 2) - m.bodyTopGap
            assertTrue(
                "Left column (stick + dpad) must fit bodyHeight on ${w}x$h",
                m.stickSize + m.dpadSize <= bodyHeight + 0.5.dp
            )
            assertTrue(
                "Right column (ABXY + stick) must fit bodyHeight on ${w}x$h",
                m.abxyClusterHeight + m.stickSize <= bodyHeight + 0.5.dp
            )
            val diagCenterDist = kotlin.math.hypot(
                ((m.abxyClusterWidth.value - m.faceButtonVisualSize.value) / 2f).toDouble(),
                ((m.abxyClusterHeight.value - m.faceButtonVisualSize.value) / 2f).toDouble()
            ).toFloat()
            assertTrue(
                "ABXY diagonal caps must not collide on ${w}x$h",
                diagCenterDist >= m.faceButtonVisualSize.value + 2f
            )
        }
    }

    @Test
    fun tabRegistry_hardStopsAtBoundariesAndExposesShortLabels() {
        val registry = com.example.core.plugins.KoreTabRegistry()
        val ordered = registry.orderedTabs()
        assertEquals(
            listOf("Home", "Library", "Android", "Cloud", "Trophies", "Downloads", "Settings"),
            ordered.map { it.shortLabel }
        )
        assertEquals(
            listOf("Home", "Library", "Android", "Downloads", "Settings"),
            registry.visibleTabs(showCloudPage = false, showTrophiesPage = false).map { it.shortLabel }
        )

        val leftEdge = registry.cycleTabWithBoundary(com.example.core.plugins.KoreTab.HOME, -1)
        assertEquals(com.example.core.plugins.KoreTab.HOME, leftEdge.targetTab)
        assertTrue(leftEdge.hitBoundary)

        val stepRight = registry.cycleTabWithBoundary(com.example.core.plugins.KoreTab.HOME, 1)
        assertEquals(com.example.core.plugins.KoreTab.LOCAL_LIBRARY, stepRight.targetTab)
        assertFalse(stepRight.hitBoundary)

        val rightEdge = registry.cycleTabWithBoundary(com.example.core.plugins.KoreTab.SETTINGS, 1)
        assertEquals(com.example.core.plugins.KoreTab.SETTINGS, rightEdge.targetTab)
        assertTrue(rightEdge.hitBoundary)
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

