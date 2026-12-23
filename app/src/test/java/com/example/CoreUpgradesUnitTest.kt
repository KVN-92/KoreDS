package com.example

import android.view.KeyEvent
import androidx.compose.ui.unit.dp
import com.example.core.plugins.KoreTab
import com.example.core.storage.FullBackupCodec
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.launcher.DetectedStandaloneEmulator
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.remote.RommClient
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionGameCrossRef
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.data.local.GridDensity
import com.example.data.local.LandscapeTopBarMode
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.scanner.MultiDiscFilter
import com.example.feature.androidapps.AndroidAppsGridMath
import com.example.feature.library.GameSortOrder
import com.example.feature.library.LibraryShelf
import com.example.feature.library.LocalLibraryDomain
import com.example.feature.library.computeExactFitConsoleGridSpec
import com.example.feature.settings.SettingsControllerNavigatorState
import com.example.feature.settings.SettingsNavOutcome
import com.example.feature.settings.SettingsRowBehavior
import com.example.feature.settings.SettingsRowSpec
import com.example.feature.shell.ControllerInputRouter
import com.example.feature.shell.ControllerMotionEngine
import com.example.feature.shell.ControllerRouteDecision
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.LandscapeTopBarStateMachine
import com.example.feature.shell.NavDirection
import com.example.feature.shell.SettingsCategory
import com.example.feature.shell.ShellInputMode
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.system.AppRefreshRate
import com.example.ui.dualscreen.DualScreenBrightnessMath
import com.example.ui.dualscreen.DualScreenSessionBridge
import com.example.util.RomHasher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CoreUpgradesUnitTest {

    @Test
    fun multiDiscFilter_hidesCueBinAndM3uReferencedDiscsAndFlagsMultiDiscParent() {
        val tempDir = Files.createTempDirectory("koreds_multidisc").toFile()
        try {
            val disc1Bin = File(tempDir, "FF7 (Disc 1).bin").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val disc1Cue = File(tempDir, "FF7 (Disc 1).cue").apply {
                writeText("FILE \"FF7 (Disc 1).bin\" BINARY\n  TRACK 01 MODE2/2352\n")
            }
            val disc2Bin = File(tempDir, "FF7 (Disc 2).bin").apply { writeBytes(byteArrayOf(4, 5, 6)) }
            val disc2Cue = File(tempDir, "FF7 (Disc 2).cue").apply {
                writeText("FILE \"FF7 (Disc 2).bin\" BINARY\n  TRACK 01 MODE2/2352\n")
            }
            val m3u = File(tempDir, "Final Fantasy VII.m3u").apply {
                writeText("FF7 (Disc 1).cue\nFF7 (Disc 2).cue\n")
            }
            val singleChd = File(tempDir, "Castlevania.chd").apply { writeBytes(byteArrayOf(7, 8, 9)) }

            val allFiles = listOf(disc1Bin, disc1Cue, disc2Bin, disc2Cue, m3u, singleChd)
            val result = MultiDiscFilter.analyzeFiles(allFiles)

            assertTrue(MultiDiscFilter.canonicalKey(disc1Bin) in result.suppressedPaths)
            assertTrue(MultiDiscFilter.canonicalKey(disc1Cue) in result.suppressedPaths)
            assertTrue(MultiDiscFilter.canonicalKey(disc2Bin) in result.suppressedPaths)
            assertTrue(MultiDiscFilter.canonicalKey(disc2Cue) in result.suppressedPaths)
            assertFalse(MultiDiscFilter.canonicalKey(m3u) in result.suppressedPaths)
            assertFalse(MultiDiscFilter.canonicalKey(singleChd) in result.suppressedPaths)
            assertTrue(MultiDiscFilter.canonicalKey(m3u) in result.multiDiscParentPaths)
            assertFalse(MultiDiscFilter.canonicalKey(singleChd) in result.multiDiscParentPaths)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun romHasher_stripsNesAndSnesHeadersAndNormalizesN64ByteSwap() {
        val payload = ByteArray(1024) { (it % 251).toByte() }
        val expectedRaw = RomHasher.computeRaMd5ForBytes(payload, consoleSlug = "gba", extension = "gba")

        // 1. NES 16-byte iNES header ("NES\x1A" + 12 bytes) stripped to match raw payload MD5
        val nesWithHeader = ByteArray(16 + payload.size)
        nesWithHeader[0] = 0x4E.toByte()
        nesWithHeader[1] = 0x45.toByte()
        nesWithHeader[2] = 0x53.toByte()
        nesWithHeader[3] = 0x1A.toByte()
        System.arraycopy(payload, 0, nesWithHeader, 16, payload.size)
        val nesResult = RomHasher.computeRaMd5ForBytes(nesWithHeader, consoleSlug = "nes", extension = "nes")
        assertEquals(expectedRaw.md5Hex, nesResult.md5Hex)
        assertTrue(nesResult.methodNote.contains("iNES", ignoreCase = true))

        // 2. SNES 512-byte SMC header (total = 1536, % 1024 == 512) stripped to match raw payload MD5
        val snesWithHeader = ByteArray(512 + payload.size)
        System.arraycopy(payload, 0, snesWithHeader, 512, payload.size)
        val snesResult = RomHasher.computeRaMd5ForBytes(snesWithHeader, consoleSlug = "snes", extension = "smc")
        assertEquals(expectedRaw.md5Hex, snesResult.md5Hex)
        assertTrue(snesResult.methodNote.contains("SMC", ignoreCase = true))

        // 3. N64 .v64 pairwise byte-swapped (0x37 0x80 0x40 0x12) matches big-endian .z64 (0x80 0x37 0x12 0x40)
        val z64 = byteArrayOf(
            0x80.toByte(), 0x37.toByte(), 0x12.toByte(), 0x40.toByte(),
            0x11.toByte(), 0x22.toByte(), 0x33.toByte(), 0x44.toByte()
        )
        val v64 = byteArrayOf(
            0x37.toByte(), 0x80.toByte(), 0x40.toByte(), 0x12.toByte(),
            0x22.toByte(), 0x11.toByte(), 0x44.toByte(), 0x33.toByte()
        )
        val z64Hash = RomHasher.computeRaMd5ForBytes(z64, consoleSlug = "n64", extension = "z64")
        val v64Hash = RomHasher.computeRaMd5ForBytes(v64, consoleSlug = "n64", extension = "v64")
        assertEquals(z64Hash.md5Hex, v64Hash.md5Hex)
        assertTrue(v64Hash.methodNote.contains("v64->z64", ignoreCase = true))
    }

    @Test
    fun fullBackupCodec_roundTripsNonSecretSettingsOverridesCollectionsAndGameMetadata() {
        val settings = UserSettings(
            rootRomsPath = "/storage/emulated/0/KoreDS/ROMs",
            buttonLayout = FaceButtonLayout.XBOX,
            focusHapticsEnabled = true,
            rommBaseUrl = "",
            rommAuthMode = RommAuthMode.OAUTH,
            rommUsername = "",
            rommAccessToken = "TOP_SECRET_OAUTH_TOKEN",
            rommApiToken = "",
            raUsername = "",
            raApiKey = "TOP_SECRET_RA_KEY",
            displayMode = DisplayMode.DUAL_SCREEN,
            swapPrimaryAndSecondaryScreens = true,
            appRefreshRate = AppRefreshRate.HZ_120,
            gridDensity = GridDensity.COMPACT,
            landscapeTopBarMode = LandscapeTopBarMode.ALWAYS_HOVER,
            hideEmptyConsoles = false,
            showHiddenGames = true,
            showCloudPage = false,
            showTrophiesPage = false,
            hiddenAndroidPackages = setOf("com.oem.bloat1", "com.oem.bloat2"),
            companionOledDimSeconds = 60,
            analogDeadzone = 0.30f,
            smoothRepeatScroll = true,
            uiSoundsEnabled = false,
            useSecondaryRomsPath = true,
            secondaryRomsPath = "/storage/1234-5678/ROMs"
        )
        val game = sampleGame(
            id = "g1",
            consoleSlug = "gba",
            title = "Metroid Fusion",
            fileName = "Metroid Fusion (USA).gba",
            customTitle = "Metroid Fusion DX",
            isFavorite = true,
            totalPlayTimeMs = 7_200_000L,
            launchCount = 4,
            secondScreenMode = SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY.storageKey,
            romMd5Hash = "abcdef1234567890abcdef1234567890",
            raGameId = 1445
        )
        val pinnedAndroid = GameEntity(
            id = "android::com.playdigious.deadcells.mobile",
            consoleSlug = "android",
            title = "Dead Cells",
            cleanSearchTitle = "dead cells",
            filePath = "com.playdigious.deadcells.mobile",
            fileName = "com.playdigious.deadcells.mobile",
            fileSizeBytes = 0L,
            isAndroidApp = true
        )
        val consoleOverride = ConsoleOverrideEntity(
            consoleSlug = "nds",
            preferredPresetId = "melonds",
            secondScreenMode = SecondScreenLaunchPolicy.RELEASE_SECOND_SCREEN.storageKey
        )
        val collection = CollectionEntity(
            id = "coll_rpg",
            name = "JRPG Classics",
            accentColorHex = 0xFFFFD54F,
            createdAt = 1000L
        )
        val ref = CollectionGameCrossRef(collectionId = "coll_rpg", gameId = "g1")

        val json = FullBackupCodec.serialize(
            settings = settings,
            consoleOverrides = listOf(consoleOverride),
            games = listOf(game, pinnedAndroid),
            collections = listOf(collection),
            collectionRefs = listOf(ref),
            exportedAtMs = 9999L
        )

        // Secrets must never appear in portable backup JSON
        assertFalse(json.contains("TOP_SECRET_OAUTH_TOKEN"))
        assertFalse(json.contains("TOP_SECRET_RA_KEY"))

        val parsed = requireNotNull(FullBackupCodec.deserialize(json)) { "Expected serialized backup JSON to deserialize" }
        assertEquals(DisplayMode.DUAL_SCREEN.name, parsed.settings.displayMode)
        assertEquals(AppRefreshRate.HZ_120.name, parsed.settings.appRefreshRate)
        assertEquals(LandscapeTopBarMode.ALWAYS_HOVER.name, parsed.settings.landscapeTopBarMode)
        assertFalse(parsed.settings.showCloudPage)
        assertFalse(parsed.settings.showTrophiesPage)
        assertEquals(listOf("com.oem.bloat1", "com.oem.bloat2"), parsed.settings.hiddenAndroidPackages)
        assertEquals(listOf("com.playdigious.deadcells.mobile"), parsed.pinnedAndroidPackages)
        assertEquals(60, parsed.settings.companionOledDimSeconds)
        assertEquals(0.30f, parsed.settings.analogDeadzone, 0.001f)
        assertEquals("/storage/1234-5678/ROMs", parsed.settings.secondaryRomsPath)
        assertEquals(1, parsed.consoleOverrides.size)
        assertEquals("melonds", parsed.consoleOverrides.first().preferredPresetId)
        assertEquals(1, parsed.collections.size)
        assertEquals("JRPG Classics", parsed.collections.first().name)
        assertEquals(
            listOf(FullBackupCodec.gamePortableKey("gba", "Metroid Fusion (USA).gba")),
            parsed.collections.first().gameKeys
        )
        assertEquals(2, parsed.games.size)
        val restoredRom = parsed.games.first { it.consoleSlug == "gba" }
        assertEquals("Metroid Fusion DX", restoredRom.customTitle)
        assertTrue(restoredRom.isFavorite)
        assertEquals(7_200_000L, restoredRom.totalPlayTimeMs)
        assertEquals(SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY.storageKey, restoredRom.secondScreenMode)
    }

    @Test
    fun controllerMotionEngine_enforces3StageRepeatDeadzoneDedupAndTriggerHysteresis() {
        // 3-stage repeat timing: 220ms initial -> 95ms (steps 1..5) -> 45ms turbo (6+)
        assertEquals(220L, ControllerMotionEngine.delayForRepeatStep(0, smoothRampEnabled = true))
        assertEquals(95L, ControllerMotionEngine.delayForRepeatStep(1, smoothRampEnabled = true))
        assertEquals(95L, ControllerMotionEngine.delayForRepeatStep(5, smoothRampEnabled = true))
        assertEquals(45L, ControllerMotionEngine.delayForRepeatStep(6, smoothRampEnabled = true))

        // Deadzone cardinal resolution
        assertNull(ControllerMotionEngine.resolveCardinalDirection(0.20f, 0.15f, deadzone = 0.25f))
        assertEquals(NavDirection.RIGHT, ControllerMotionEngine.resolveCardinalDirection(0.65f, 0.20f, deadzone = 0.25f))
        assertEquals(NavDirection.UP, ControllerMotionEngine.resolveCardinalDirection(0.10f, -0.70f, deadzone = 0.25f))

        // Analog L2/R2 hysteresis & 35ms HAT/DPAD deduplication
        var nowMs = 1000L
        val steps = mutableListOf<NavDirection>()
        var l2Count = 0
        var r2Count = 0
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val engine = ControllerMotionEngine(
                scope = scope,
                onDirectionalStep = { steps.add(it) },
                onTriggerL2 = { l2Count++ },
                onTriggerR2 = { r2Count++ },
                onRightStickCompanionScroll = {},
                onRightStickPage = {},
                clockMs = { nowMs }
            )

            // Digital DPAD down at t=1000ms
            engine.onDigitalDpadDown(NavDirection.DOWN, smoothRampEnabled = true)
            assertEquals(listOf(NavDirection.DOWN), steps)

            // Same-frame HAT axis at t=1010ms (within 35ms dedup window) must NOT double-fire
            nowMs = 1010L
            engine.onAxesChanged(
                leftX = 0f, leftY = 0f, hatX = 0f, hatY = 1f,
                lTrigger = 0f, rTrigger = 0f, rightX = 0f, rightY = 0f,
                deadzone = 0.25f, smoothRampEnabled = true,
                isDualScreenCompanionVisible = false, isGameGridActive = true
            )
            assertEquals(1, steps.size)
            engine.onDigitalDpadUp(NavDirection.DOWN)

            // Analog L2 press >= 0.55 fires once, stays latched at 0.40, releases at 0.20, fires again at 0.80
            nowMs = 1100L
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.60f, 0f, 0f, 0f, 0.25f, true, false, true)
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.40f, 0f, 0f, 0f, 0.25f, true, false, true)
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.75f, 0f, 0f, 0f, 0.25f, true, false, true)
            assertEquals(1, l2Count)
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.20f, 0f, 0f, 0f, 0.25f, true, false, true)
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.80f, 0f, 0f, 0f, 0.25f, true, false, true)
            assertEquals(2, l2Count)
            assertEquals(0, r2Count)
            engine.reset()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun smartEmulatorResolver_perGameSecondScreenPolicyOverridesConsoleAndDefault() {
        val melonPreset = ConsoleCatalog.emulatorPresets.first { it.id == "melonds" }
        val inventory = EmulatorInventorySnapshot(
            installedStandalone = listOf(
                DetectedStandaloneEmulator(
                    preset = melonPreset,
                    installedPackageName = melonPreset.packageName,
                    appLabel = melonPreset.displayName
                )
            )
        )
        val consoleReleaseOverride = ConsoleOverrideEntity(
            consoleSlug = "nds",
            secondScreenMode = SecondScreenLaunchPolicy.RELEASE_SECOND_SCREEN.storageKey
        )

        // NDS default & console override release 2nd screen
        val defaultNdsGame = sampleGame(id = "nds1", consoleSlug = "nds", title = "Mario Kart DS", fileName = "mkds.nds")
        val resolvedDefault = SmartEmulatorResolver.resolveForGame(defaultNdsGame, consoleReleaseOverride, inventory)
        assertTrue(resolvedDefault.releasesSecondScreen)

        // Per-game override KEEP_COMPANION wins over both console override and NDS default
        val keepCompanionGame = defaultNdsGame.copy(
            secondScreenMode = SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY.storageKey
        )
        val resolvedOverride = SmartEmulatorResolver.resolveForGame(keepCompanionGame, consoleReleaseOverride, inventory)
        assertFalse(resolvedOverride.releasesSecondScreen)
    }

    @Test
    fun localLibraryDomain_supportsHideEmptyConsolesGlobalSearchFavoritesCollectionsAndHiddenFilter() {
        val gbaFav = sampleGame(id = "g1", consoleSlug = "gba", title = "Golden Sun", fileName = "gs.gba", isFavorite = true)
        val snesHidden = sampleGame(id = "g2", consoleSlug = "snes", title = "Chrono Trigger", fileName = "ct.sfc", isHidden = true)
        val ndsGame = sampleGame(id = "g3", consoleSlug = "nds", title = "Advance Wars DS", fileName = "awds.nds", customTitle = "Advance Wars: Dual Strike")
        val games = listOf(gbaFav, snesHidden, ndsGame)

        // Empty consoles are permanently hidden regardless of legacy hideEmptyConsoles flag
        val folders = LocalLibraryDomain.buildConsoleFolders(
            games = games,
            overrides = emptyMap(),
            query = "",
            hideEmptyConsoles = false,
            showHidden = false
        )
        assertEquals(setOf("gba", "nds"), folders.map { it.system.slug }.toSet())
        assertEquals(0, LocalLibraryDomain.countHiddenEmptyConsoles(games, hideEmptyConsoles = true, showHidden = false))

        // Global Home Search matches customTitle and hides hidden games when showHidden=false
        val searchHits = LocalLibraryDomain.filterGlobalSearchGames(games, query = "Dual Strike", showHidden = false)
        assertEquals(listOf("g3"), searchHits.map { it.id })
        assertTrue(LocalLibraryDomain.filterGlobalSearchGames(games, query = "Chrono", showHidden = false).isEmpty())
        assertEquals(listOf("g2"), LocalLibraryDomain.filterGlobalSearchGames(games, query = "Chrono", showHidden = true).map { it.id })

        // Favorites shelf
        val favShelf = LocalLibraryDomain.filterAndSortGames(
            games = games,
            consoleSlug = null,
            query = "",
            sort = GameSortOrder.TITLE,
            showHidden = false,
            shelf = LibraryShelf.Favorites,
            collectionGameIds = emptySet()
        )
        assertEquals(listOf("g1"), favShelf.map { it.id })

        // Custom Collection shelf
        val customShelf = LocalLibraryDomain.filterAndSortGames(
            games = games,
            consoleSlug = null,
            query = "",
            sort = GameSortOrder.TITLE,
            showHidden = false,
            shelf = LibraryShelf.CustomCollection("coll_1"),
            collectionGameIds = setOf("g3")
        )
        assertEquals(listOf("g3"), customShelf.map { it.id })
    }

    @Test
    fun fileNameSanitizers_andRommTransferEngine_normalizeUrlsPreCheckLowStorageAndPersistHistory() {
        val tempDir = Files.createTempDirectory("koreds_romm_engine").toFile()
        try {
            assertEquals("http://192.168.1.50:8080", RommClient.normalizeServerUrl("192.168.1.50:8080/"))
            assertEquals("http://romm.local:8080", RommClient.normalizeServerUrl("romm.local:8080"))
            assertEquals("https://romm.example.com", RommClient.normalizeServerUrl("romm.example.com/"))
            assertEquals("https://romm.example.com:8443", RommClient.normalizeServerUrl("https://romm.example.com:8443/"))

            val historyFile = File(tempDir, "romm_download_history.json")
            val romsRoot = File(tempDir, "ROMs")

            // Simulate only 10 MB free space while requesting a 64 MB ROM -> Low Storage pre-check fails cleanly
            val rommLowDisk = RommClient(
                historyFile = historyFile,
                availableBytesProvider = { 10L * 1024L * 1024L }
            )
            assertEquals("Super Mario World (USA).sfc", rommLowDisk.sanitizeRomFileName("Super Mario World (USA).sfc", 42))
            assertEquals("payload.bin", rommLowDisk.sanitizeRomFileName("../../etc/payload.bin", 42))
            assertEquals("payload.bin", rommLowDisk.sanitizeRomFileName("..\\..\\payload.bin", 42))
            assertEquals("rom_42.bin", rommLowDisk.sanitizeRomFileName("..", 42))
            assertEquals("rom_42.bin", rommLowDisk.sanitizeRomFileName("   ", 42))

            rommLowDisk.enqueueDownload(
                rawBaseUrl = "192.168.1.50:8080",
                authToken = "Bearer test",
                rom = com.example.data.remote.RommRomItem(
                    id = 501,
                    platformId = 1,
                    name = "Xenogears",
                    fileName = "Xenogears.chd",
                    fileSizeBytes = 64L * 1024L * 1024L,
                    platformSlug = "psx",
                    mappedLocalSlug = "psx",
                    coverUrl = null
                ),
                rootRomsPath = romsRoot.absolutePath,
                onDownloadCompleted = { _, _ -> }
            )

            val deadline = System.currentTimeMillis() + 3_000L
            while (
                rommLowDisk.downloads.value.firstOrNull()?.status != com.example.data.remote.DownloadStatus.FAILED &&
                System.currentTimeMillis() < deadline
            ) {
                Thread.sleep(15L)
            }

            val tasks = rommLowDisk.downloads.value
            assertEquals(1, tasks.size)
            assertEquals(com.example.data.remote.DownloadStatus.FAILED, tasks.first().status)
            assertTrue(
                "Expected low storage / disk space warning in '${tasks.first().errorMessage}'",
                tasks.first().errorMessage.orEmpty().let { msg ->
                    msg.contains("Low Storage", ignoreCase = true) ||
                        msg.contains("space", ignoreCase = true) ||
                        msg.contains("storage", ignoreCase = true)
                }
            )
            assertTrue("History file should persist failed download across restarts", historyFile.isFile)

            // Reloading a brand-new RommClient restores finished download history until cleared with X
            val rommReloaded = RommClient(historyFile = historyFile)
            assertEquals(1, rommReloaded.downloads.value.size)
            assertEquals(501, rommReloaded.downloads.value.first().romId)

            rommReloaded.clearFinishedDownloads()
            assertTrue(rommReloaded.downloads.value.isEmpty())

            assertEquals("Chrono Trigger", KoreWorkspaceManager.romBaseName("Chrono Trigger.sfc"))
            assertEquals("game", KoreWorkspaceManager.romBaseName(".."))
            assertEquals("game", KoreWorkspaceManager.romBaseName("../.."))
            assertEquals("secret", KoreWorkspaceManager.romBaseName("../../secret.zip"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun landscapeTopBarStateMachine_handlesAutoHideTouchPinControllerTakeoverAndModes() {
        // 1. Launch in AUTO shows briefly then auto-hides after timer
        val entered = LandscapeTopBarStateMachine.onLandscapeEntered(LandscapeTopBarMode.AUTO)
        assertEquals(ShellInputMode.CONTROLLER, entered.inputMode)
        assertTrue(entered.isVisible)
        assertTrue(entered.shouldScheduleAutoHide)
        val afterDelay = LandscapeTopBarStateMachine.onAutoHideTimerExpired(entered, LandscapeTopBarMode.AUTO)
        assertFalse(afterDelay.isVisible)

        // 2. LB/RB reveals bar & schedules 2.5s auto-hide; D-pad hides immediately
        val lbPressed = LandscapeTopBarStateMachine.onControllerTabSwitch(LandscapeTopBarMode.AUTO)
        assertTrue(lbPressed.isVisible)
        assertTrue(lbPressed.shouldScheduleAutoHide)
        val dpadMoved = LandscapeTopBarStateMachine.onControllerDirectionalInput(LandscapeTopBarMode.AUTO)
        assertFalse(dpadMoved.isVisible)
        assertFalse(dpadMoved.shouldScheduleAutoHide)

        // 3. Touch pins bar visible in AUTO without scheduling auto-hide; timer expiry keeps it visible
        val touched = LandscapeTopBarStateMachine.onPrimaryScreenTouched(LandscapeTopBarMode.AUTO)
        assertEquals(ShellInputMode.TOUCH, touched.inputMode)
        assertTrue(touched.isVisible)
        assertFalse(touched.shouldScheduleAutoHide)
        val stillPinned = LandscapeTopBarStateMachine.onAutoHideTimerExpired(touched, LandscapeTopBarMode.AUTO)
        assertTrue(stillPinned.isVisible)

        // 4. Any controller button switches back from TOUCH to CONTROLLER and schedules auto-hide
        val buttonBack = LandscapeTopBarStateMachine.onControllerOtherButtonInput(touched, LandscapeTopBarMode.AUTO)
        assertEquals(ShellInputMode.CONTROLLER, buttonBack.inputMode)
        assertTrue(buttonBack.isVisible)
        assertTrue(buttonBack.shouldScheduleAutoHide)
        val hiddenAgain = LandscapeTopBarStateMachine.onAutoHideTimerExpired(buttonBack, LandscapeTopBarMode.AUTO)
        assertFalse(hiddenAgain.isVisible)

        // 5. ALWAYS_HOVER keeps bar visible even on D-pad and timer expiry
        val hoverDpad = LandscapeTopBarStateMachine.onControllerDirectionalInput(LandscapeTopBarMode.ALWAYS_HOVER)
        assertTrue(hoverDpad.isVisible)
        assertFalse(hoverDpad.shouldScheduleAutoHide)

        // 6. ALWAYS_AUTO_HIDE schedules auto-hide even after screen touch
        val autoHideTouch = LandscapeTopBarStateMachine.onPrimaryScreenTouched(LandscapeTopBarMode.ALWAYS_AUTO_HIDE)
        assertEquals(ShellInputMode.TOUCH, autoHideTouch.inputMode)
        assertTrue(autoHideTouch.isVisible)
        assertTrue(autoHideTouch.shouldScheduleAutoHide)
        val autoHideExpired = LandscapeTopBarStateMachine.onAutoHideTimerExpired(
            autoHideTouch,
            LandscapeTopBarMode.ALWAYS_AUTO_HIDE
        )
        assertFalse(autoHideExpired.isVisible)
    }

    @Test
    fun controllerMotionEngine_deduplicatesCompositeAnalogAndDigitalL2R2AndArbitratesStickVsDpad() {
        var nowMs = 5_000L
        val steps = mutableListOf<NavDirection>()
        var l2Count = 0
        var r2Count = 0
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val engine = ControllerMotionEngine(
                scope = scope,
                onDirectionalStep = { steps.add(it) },
                onTriggerL2 = { l2Count++ },
                onTriggerR2 = { r2Count++ },
                onRightStickCompanionScroll = {},
                onRightStickPage = {},
                clockMs = { nowMs }
            )

            // 1. Composite L2: Analog AXIS_LTRIGGER crosses 0.55f, then digital KEYCODE_BUTTON_L2 fires 6ms later -> single fire
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.82f, 0f, 0f, 0f, 0.25f, true, false, true)
            nowMs += 6L
            engine.onDigitalTrigger(isLeft = true, isDown = true)
            assertEquals(1, l2Count)

            // Releasing only digital while analog stays pressed keeps latch closed
            nowMs += 20L
            engine.onDigitalTrigger(isLeft = true, isDown = false)
            engine.onDigitalTrigger(isLeft = true, isDown = true)
            assertEquals(1, l2Count)

            // Full release of both analog (<= 0.20f) and digital + > 140ms post-fire lockout allows next clean fire
            engine.onDigitalTrigger(isLeft = true, isDown = false)
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.0f, 0f, 0f, 0f, 0.25f, true, false, true)
            nowMs += 160L
            engine.onDigitalTrigger(isLeft = true, isDown = true)
            assertEquals(2, l2Count)
            engine.onDigitalTrigger(isLeft = true, isDown = false)

            // 2. Reverse composite R2: Digital KEYCODE_BUTTON_R2 down first, then analog AXIS_RTRIGGER crosses 0.55f -> single fire
            nowMs += 200L
            engine.onDigitalTrigger(isLeft = false, isDown = true)
            nowMs += 8L
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0f, 0.91f, 0f, 0f, 0.25f, true, false, true)
            assertEquals(1, r2Count)
            engine.onDigitalTrigger(isLeft = false, isDown = false)
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.25f, true, false, true)

            // 3. Stick + synthetic/digital D-pad mutual hold arbitration -> single step, zero double-step
            nowMs += 250L
            engine.onAxesChanged(0f, 0.85f, 0f, 0f, 0f, 0f, 0f, 0f, 0.25f, true, false, true)
            assertEquals(listOf(NavDirection.DOWN), steps)
            nowMs += 12L
            engine.onDigitalDpadDown(NavDirection.DOWN, smoothRampEnabled = true)
            assertEquals("Synthetic/simultaneous DPAD_DOWN while stick is held must not double-step", 1, steps.size)
            engine.onDigitalDpadUp(NavDirection.DOWN)
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.25f, true, false, true)

            // Trailing synthetic DPAD_DOWN within 85ms of analog release is also absorbed
            nowMs += 40L
            engine.onDigitalDpadDown(NavDirection.DOWN, smoothRampEnabled = true)
            assertEquals(1, steps.size)
            engine.onDigitalDpadUp(NavDirection.DOWN)

            engine.reset()
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun controllerInputRouter_mapsNintendoEastConfirmSouthBackAndSupportsSwapAbOverride() {
        // Swap Physical A/B Signals override swaps positional A <-> B cleanly
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_B,
            ControllerInputRouter.resolvePositionalKeyCode(
                keyCode = KeyEvent.KEYCODE_BUTTON_A,
                device = null,
                swapPhysicalAbSignals = true
            )
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_A,
            ControllerInputRouter.resolvePositionalKeyCode(
                keyCode = KeyEvent.KEYCODE_BUTTON_B,
                device = null,
                swapPhysicalAbSignals = true
            )
        )
        assertEquals(
            KeyEvent.KEYCODE_BUTTON_X,
            ControllerInputRouter.resolvePositionalKeyCode(
                keyCode = KeyEvent.KEYCODE_BUTTON_X,
                device = null,
                swapPhysicalAbSignals = true
            )
        )

        // Nintendo Layout: Physical East (KEYCODE_BUTTON_B) = SynthesizeConfirm; held repeats consumed; Physical South (KEYCODE_BUTTON_A) = Back
        val ninConfirmDown = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.SETTINGS,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false }
        )
        assertEquals(ControllerRouteDecision.SynthesizeConfirm, ninConfirmDown)

        val ninConfirmRepeat = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 2,
            currentTab = KoreTab.SETTINGS,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false }
        )
        assertEquals(ControllerRouteDecision.Consumed, ninConfirmRepeat)

        var ninBackFired = false
        val ninBackDown = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_A,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.SETTINGS,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { ninBackFired = true; true }
        )
        assertEquals(ControllerRouteDecision.Consumed, ninBackDown)
        assertTrue(ninBackFired)

        // Xbox Layout: Physical South (KEYCODE_BUTTON_A) = SynthesizeConfirm; Physical East (KEYCODE_BUTTON_B) = Back
        val xboxConfirmDown = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_A,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.SETTINGS,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.XBOX,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false }
        )
        assertEquals(ControllerRouteDecision.SynthesizeConfirm, xboxConfirmDown)
    }

    @Test
    fun exactFitConsoleGridSpec_fitsZeroCutOffAcross16x9TopAndSwapped31x27CompanionScreens() {
        for (density in GridDensity.entries) {
            val top16x9 = computeExactFitConsoleGridSpec(
                availableWidth = 936.dp,
                availableHeight = 484.dp,
                consoleMinCellWidth = 172.dp,
                gridSpacing = 12.dp,
                gridDensity = density
            )
            val totalHeight16x9 = top16x9.cardHeight * top16x9.rows + top16x9.spacing * (top16x9.rows - 1)
            assertTrue("16:9 total height ($totalHeight16x9) must never exceed 484.dp", totalHeight16x9 <= 484.dp)

            val swapped31x27 = computeExactFitConsoleGridSpec(
                availableWidth = 596.dp,
                availableHeight = 484.dp,
                consoleMinCellWidth = 172.dp,
                gridSpacing = 12.dp,
                gridDensity = density
            )
            val totalHeight31x27 = swapped31x27.cardHeight * swapped31x27.rows + swapped31x27.spacing * (swapped31x27.rows - 1)
            assertTrue("31:27 total height ($totalHeight31x27) must never exceed 484.dp", totalHeight31x27 <= 484.dp)
            assertTrue("16:9 should fit more columns than narrower 31:27 swapped display", top16x9.columns > swapped31x27.columns)
        }
    }

    @Test
    fun settingsControllerNavigator_stepsRowsCyclesOptionsTogglesSwitchesAndSubActions() {
        var immersive = true
        var densityIdx = 1
        var deadzone = 0.25f
        val firedSubActions = mutableListOf<Int>()

        val nav = SettingsControllerNavigatorState()
        nav.updateRows(
            listOf(
                SettingsRowSpec("immersive_mode", SettingsRowBehavior.Toggle({ immersive }, { immersive = it })),
                SettingsRowSpec("grid_density", SettingsRowBehavior.Cycle(3, { densityIdx }, { densityIdx = it })),
                SettingsRowSpec(
                    "analog_deadzone",
                    SettingsRowBehavior.Stepper(
                        onStepLeft = { deadzone -= 0.05f; true },
                        onStepRight = { deadzone += 0.05f; true }
                    )
                ),
                SettingsRowSpec("esde_folders", SettingsRowBehavior.ActionGroup(subActionCount = 3))
            )
        )
        nav.registerAction("esde_folders", 0) { firedSubActions.add(0) }
        nav.registerAction("esde_folders", 1) { firedSubActions.add(1) }
        nav.registerAction("esde_folders", 2) { firedSubActions.add(2) }

        assertEquals("immersive_mode", nav.focusedRowId)
        assertFalse(nav.isOnBottomRow)

        // Toggle via Left (OFF) and Confirm (back ON)
        assertEquals(SettingsNavOutcome.ADJUSTED_VALUE, nav.dispatch(GridNavEvent.MOVE_LEFT))
        assertFalse(immersive)
        assertEquals(SettingsNavOutcome.ACTIVATED, nav.dispatch(GridNavEvent.CONFIRM))
        assertTrue(immersive)

        // Move Down to Cycle row and step Right
        assertEquals(SettingsNavOutcome.MOVED_FOCUS, nav.dispatch(GridNavEvent.MOVE_DOWN))
        assertEquals("grid_density", nav.focusedRowId)
        assertEquals(SettingsNavOutcome.ADJUSTED_VALUE, nav.dispatch(GridNavEvent.MOVE_RIGHT))
        assertEquals(2, densityIdx)

        // Move Down to Stepper row
        assertEquals(SettingsNavOutcome.MOVED_FOCUS, nav.dispatch(GridNavEvent.MOVE_DOWN))
        assertEquals("analog_deadzone", nav.focusedRowId)
        assertEquals(SettingsNavOutcome.ADJUSTED_VALUE, nav.dispatch(GridNavEvent.MOVE_RIGHT))
        assertEquals(0.30f, deadzone, 0.001f)

        // Move Down to bottom ActionGroup(3) row -> bottom overlap only reports true when content pane is focused
        assertEquals(SettingsNavOutcome.MOVED_FOCUS, nav.dispatch(GridNavEvent.MOVE_DOWN))
        assertEquals("esde_folders", nav.focusedRowId)
        assertFalse(nav.isOnBottomRow)
        nav.isContentFocused = true
        assertTrue(nav.isOnBottomRow)
        assertEquals(SettingsNavOutcome.MOVED_FOCUS, nav.dispatch(GridNavEvent.MOVE_RIGHT))
        assertEquals(SettingsNavOutcome.MOVED_FOCUS, nav.dispatch(GridNavEvent.MOVE_RIGHT))
        assertEquals(2, nav.focusedSubIndex)
        assertEquals(SettingsNavOutcome.ACTIVATED, nav.dispatch(GridNavEvent.CONFIRM))
        assertEquals(listOf(2), firedSubActions)
    }

    @Test
    fun defaultUserSettings_enablesImmersionModeByDefaultAndRoundTripsInBackup() {
        val defaults = UserSettings(
            rootRomsPath = "/storage/emulated/0/KoreDS/ROMs",
            buttonLayout = FaceButtonLayout.NINTENDO,
            focusHapticsEnabled = true,
            rommBaseUrl = "",
            rommAuthMode = RommAuthMode.OAUTH,
            rommUsername = "",
            rommAccessToken = "",
            rommApiToken = "",
            raUsername = "",
            raApiKey = ""
        )
        assertTrue("Immersion Mode must default to ON", defaults.immersiveMode)
        assertTrue("Swap Physical A/B Signals must default to ON for Nintendo layout", defaults.swapPhysicalAbSignals)
        assertEquals(FaceButtonLayout.NINTENDO, defaults.buttonLayout)
        assertTrue(FaceButtonLayout.NINTENDO.isNintendoLike)
        assertTrue(FaceButtonLayout.AYN.isNintendoLike)
        assertFalse(FaceButtonLayout.XBOX.isNintendoLike)
        assertEquals("KVN-92/KoreDS", defaults.githubRepo)
        assertTrue("GitHub updates must be configured by default", defaults.isGitHubUpdatesConfigured)

        val custom = defaults.copy(immersiveMode = false, swapPhysicalAbSignals = false)
        val json = FullBackupCodec.serialize(
            settings = custom,
            consoleOverrides = emptyList(),
            games = emptyList(),
            collections = emptyList(),
            collectionRefs = emptyList(),
            exportedAtMs = 1234L
        )
        val restored = requireNotNull(FullBackupCodec.deserialize(json))
        assertFalse(restored.settings.immersiveMode)
        assertFalse(restored.settings.swapPhysicalAbSignals)
    }

    @Test
    fun androidAppsGridMath_builds6x3AlphabeticalSectionsAndNavigatesRail() {
        assertEquals(6, AndroidAppsGridMath.COLS)
        assertEquals(3, AndroidAppsGridMath.ROWS)
        assertEquals(18, AndroidAppsGridMath.PAGE_SIZE)
        assertEquals('#', AndroidAppsGridMath.letterForLabel("1Password"))
        assertEquals('A', AndroidAppsGridMath.letterForLabel("alpha"))
        assertEquals('Z', AndroidAppsGridMath.letterForLabel("Zelda"))

        val apps = (0 until 7).map { i ->
            com.example.data.scanner.InstalledAppInfo(packageName = "pkg.a$i", label = "App ${i + 1}")
        } + listOf(
            com.example.data.scanner.InstalledAppInfo(packageName = "pkg.d1", label = "Dolphin"),
            com.example.data.scanner.InstalledAppInfo(packageName = "pkg.m1", label = "Music")
        )
        val sections = AndroidAppsGridMath.buildSections(apps)
        assertEquals(listOf('A', 'D', 'M'), sections.map { it.letter })

        // Right edge of row 0 (col 5 = index 5) enters the # A-Z rail on letter A
        val enterRail = AndroidAppsGridMath.moveGridFocus(
            state = com.example.feature.androidapps.AndroidAppsFocusState(appIndex = 5, isOnRail = false, railLetter = 'A'),
            sections = sections,
            event = GridNavEvent.MOVE_RIGHT
        )
        assertTrue(enterRail.isOnRail)
        assertEquals('A', enterRail.railLetter)

        // Down on rail skips empty letters (B, C) and lands on D, live-scrolling to D's first app (index 7)
        val railDown = AndroidAppsGridMath.moveGridFocus(enterRail, sections, GridNavEvent.MOVE_DOWN)
        assertTrue(railDown.isOnRail)
        assertEquals('D', railDown.railLetter)
        assertEquals(7, railDown.appIndex)

        // Left from rail exits onto the first app of letter D
        val exitRail = AndroidAppsGridMath.moveGridFocus(railDown, sections, GridNavEvent.MOVE_LEFT)
        assertFalse(exitRail.isOnRail)
        assertEquals(7, exitRail.appIndex)
        assertEquals('D', exitRail.railLetter)
    }

    @Test
    fun koreWorkspaceManager_formatsFriendlyFolderBadgesWithoutRawPaths() {
        val internal = com.example.core.storage.KoreWorkspaceManager.formatFriendlyFolderBadge("/storage/emulated/0/KoreDS")
        assertFalse("Badge must not expose /storage/", internal.contains("/storage/"))
        assertTrue(internal.contains("KoreDS"))
        assertEquals("Not Selected", com.example.core.storage.KoreWorkspaceManager.formatFriendlyFolderBadge(""))
    }

    @Test
    fun controllerInputRouter_alwaysReleasesDpadAndTriggerLatchesOnActionUp() {
        var dpadReleased: NavDirection? = null
        var triggerReleased: Pair<Boolean, Boolean>? = null

        ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
            action = KeyEvent.ACTION_UP,
            repeatCount = 0,
            currentTab = KoreTab.HOME,
            isPadTestCapturing = false,
            isTextEditing = true,
            buttonLayout = FaceButtonLayout.AYN,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false },
            isGridNavLocked = false,
            onGridDpadUp = { dpadReleased = it }
        )
        assertEquals(NavDirection.RIGHT, dpadReleased)

        ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_R2,
            action = KeyEvent.ACTION_UP,
            repeatCount = 0,
            currentTab = KoreTab.HOME,
            isPadTestCapturing = false,
            isTextEditing = true,
            buttonLayout = FaceButtonLayout.AYN,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false },
            isQuickBladeOpen = true,
            onTriggerKey = { isLeft, isDown -> triggerReleased = isLeft to isDown }
        )
        assertEquals(false to false, triggerReleased)
    }

    @Test
    fun controllerMotionEngine_resetDirectionalHoldsPreservesCompositeTriggerLatch() {
        var nowMs = 10_000L
        var l2Count = 0
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val engine = ControllerMotionEngine(
                scope = scope,
                onDirectionalStep = {},
                onTriggerL2 = { l2Count++ },
                onTriggerR2 = {},
                onRightStickCompanionScroll = {},
                onRightStickPage = {},
                clockMs = { nowMs }
            )
            // Digital L2 fires and calls resetDirectionalHolds() inside handleTopLevelPageSwitch
            engine.onDigitalTrigger(isLeft = true, isDown = true)
            assertEquals(1, l2Count)
            engine.resetDirectionalHolds()

            // Hall analog trigger arriving 6ms later must stay suppressed (single page switch)
            nowMs += 6L
            engine.onAxesChanged(0f, 0f, 0f, 0f, 0.85f, 0f, 0f, 0f, 0.25f, true, false, true)
            assertEquals("resetDirectionalHolds must preserve composite L2 latch", 1, l2Count)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun dualScreenBrightnessMath_syncedAndSplitWithOledDimFallback() {
        val synced = DualScreenBrightnessMath.compute(
            isDualScreenActive = true,
            isSplitEnabled = false,
            syncedBrightnessLevel = 160,
            topScreenBrightness = 240,
            bottomScreenBrightness = 60,
            swapScreens = false
        )
        assertFalse(synced.isSplitActive)
        assertEquals(160, synced.systemHardwareLevel)
        assertEquals(DualScreenBrightnessMath.BRIGHTNESS_OVERRIDE_NONE, synced.primaryWindowBrightness, 0.001f)
        assertEquals(DualScreenBrightnessMath.BRIGHTNESS_OVERRIDE_NONE, synced.secondaryWindowBrightness, 0.001f)
        assertEquals(0f, synced.primaryOledDimAlpha, 0.001f)
        assertEquals(0f, synced.secondaryOledDimAlpha, 0.001f)

        val splitSingleScreen = DualScreenBrightnessMath.compute(
            isDualScreenActive = false,
            isSplitEnabled = true,
            syncedBrightnessLevel = 120,
            topScreenBrightness = 255,
            bottomScreenBrightness = 10,
            swapScreens = false
        )
        assertFalse(splitSingleScreen.isSplitActive)
        assertEquals(120, splitSingleScreen.systemHardwareLevel)

        val splitNormal = DualScreenBrightnessMath.compute(
            isDualScreenActive = true,
            isSplitEnabled = true,
            syncedBrightnessLevel = 150,
            topScreenBrightness = 255,
            bottomScreenBrightness = 10,
            swapScreens = false
        )
        assertTrue(splitNormal.isSplitActive)
        assertEquals(255, splitNormal.systemHardwareLevel)
        assertEquals(1.0f, splitNormal.primaryWindowBrightness, 0.01f)
        assertEquals(0f, splitNormal.primaryOledDimAlpha, 0.001f)
        assertTrue(splitNormal.secondaryOledDimAlpha > 0f)
        assertTrue(splitNormal.secondaryOledDimAlpha <= DualScreenBrightnessMath.MAX_OLED_DIM_ALPHA)

        val splitSwapped = DualScreenBrightnessMath.compute(
            isDualScreenActive = true,
            isSplitEnabled = true,
            syncedBrightnessLevel = 150,
            topScreenBrightness = 255,
            bottomScreenBrightness = 10,
            swapScreens = true
        )
        assertTrue(splitSwapped.primaryOledDimAlpha > 0f)
        assertTrue(splitSwapped.primaryOledDimAlpha <= DualScreenBrightnessMath.MAX_OLED_DIM_ALPHA)
        assertEquals(0f, splitSwapped.secondaryOledDimAlpha, 0.001f)
        assertEquals(1.0f, splitSwapped.secondaryWindowBrightness, 0.01f)
    }

    @Test
    fun dualScreenSessionBridge_preventsLaunchLoopsAndRespectsSuppression() {
        try {
            DualScreenSessionBridge.resetForTesting()
            assertTrue(
                DualScreenSessionBridge.shouldLaunchSecondaryHome(
                    nowMs = 1_000L,
                    dualScreenAllowed = true,
                    manualSleepActive = false,
                    hasSecondaryDisplay = true
                )
            )

            // Suppressed or sleeping or already resumed blocks launch
            DualScreenSessionBridge.suppressSecondaryHomeAutoLaunch = true
            assertFalse(
                DualScreenSessionBridge.shouldLaunchSecondaryHome(
                    nowMs = 1_000L,
                    dualScreenAllowed = true,
                    manualSleepActive = false,
                    hasSecondaryDisplay = true
                )
            )
            DualScreenSessionBridge.suppressSecondaryHomeAutoLaunch = false
            assertFalse(
                DualScreenSessionBridge.shouldLaunchSecondaryHome(
                    nowMs = 1_000L,
                    dualScreenAllowed = true,
                    manualSleepActive = true,
                    hasSecondaryDisplay = true
                )
            )
            DualScreenSessionBridge.isSecondaryHomeResumed = true
            assertFalse(
                DualScreenSessionBridge.shouldLaunchSecondaryHome(
                    nowMs = 1_000L,
                    dualScreenAllowed = true,
                    manualSleepActive = false,
                    hasSecondaryDisplay = true
                )
            )
            DualScreenSessionBridge.isSecondaryHomeResumed = false

            // Launch cooldown (1500ms)
            DualScreenSessionBridge.recordSecondaryHomeLaunch(2_000L)
            assertFalse(
                DualScreenSessionBridge.shouldLaunchSecondaryHome(
                    nowMs = 3_000L,
                    dualScreenAllowed = true,
                    manualSleepActive = false,
                    hasSecondaryDisplay = true
                )
            )
            assertTrue(
                DualScreenSessionBridge.shouldLaunchSecondaryHome(
                    nowMs = 3_600L,
                    dualScreenAllowed = true,
                    manualSleepActive = false,
                    hasSecondaryDisplay = true
                )
            )

            // MainActivity bring-to-front resumed guard and 1200ms cooldown
            assertTrue(DualScreenSessionBridge.shouldBringMainToFront(nowMs = 4_000L))
            DualScreenSessionBridge.isMainActivityResumed = true
            assertFalse(DualScreenSessionBridge.shouldBringMainToFront(nowMs = 4_000L))
            DualScreenSessionBridge.isMainActivityResumed = false
            DualScreenSessionBridge.recordMainBringToFront(4_000L)
            assertFalse(DualScreenSessionBridge.shouldBringMainToFront(nowMs = 4_900L))
            assertTrue(DualScreenSessionBridge.shouldBringMainToFront(nowMs = 5_300L))
        } finally {
            DualScreenSessionBridge.resetForTesting()
        }
    }

    @Test
    fun settingsCategories_hasTenBalancedCategoriesAndBackupRoundTrip() {
        assertEquals(10, SettingsCategory.entries.size)
        assertEquals(SettingsCategory.DISPLAY, SettingsCategory.entries.first())

        val settings = UserSettings(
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
            dualScreenBrightnessSplit = true,
            topScreenBrightness = 220,
            bottomScreenBrightness = 75
        )
        val json = FullBackupCodec.serialize(
            settings = settings,
            consoleOverrides = emptyList(),
            games = emptyList(),
            collections = emptyList(),
            collectionRefs = emptyList(),
            exportedAtMs = 12345L
        )
        val parsed = FullBackupCodec.deserialize(json)
        assertTrue(parsed.settings.dualScreenBrightnessSplit)
        assertEquals(220, parsed.settings.topScreenBrightness)
        assertEquals(75, parsed.settings.bottomScreenBrightness)
    }

    private fun sampleGame(
        id: String,
        consoleSlug: String,
        title: String,
        fileName: String,
        customTitle: String? = null,
        isFavorite: Boolean = false,
        isHidden: Boolean = false,
        totalPlayTimeMs: Long = 0L,
        launchCount: Int = 0,
        secondScreenMode: String? = null,
        romMd5Hash: String? = null,
        raGameId: Int? = null
    ) = GameEntity(
        id = id,
        consoleSlug = consoleSlug,
        title = title,
        cleanSearchTitle = title.lowercase(),
        filePath = "/storage/emulated/0/KoreDS/ROMs/$consoleSlug/$fileName",
        fileName = fileName,
        fileSizeBytes = 1024L,
        customTitle = customTitle,
        isFavorite = isFavorite,
        isHidden = isHidden,
        totalPlayTimeMs = totalPlayTimeMs,
        launchCount = launchCount,
        secondScreenMode = secondScreenMode,
        romMd5Hash = romMd5Hash,
        raGameId = raGameId
    )
}
