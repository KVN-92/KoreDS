package com.example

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
import com.example.feature.library.GameSortOrder
import com.example.feature.library.LibraryShelf
import com.example.feature.library.LocalLibraryDomain
import com.example.feature.shell.ControllerMotionEngine
import com.example.feature.shell.LandscapeTopBarStateMachine
import com.example.feature.shell.NavDirection
import com.example.feature.shell.ShellInputMode
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.system.AppRefreshRate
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
            games = listOf(game),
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
        assertEquals(1, parsed.games.size)
        assertEquals("Metroid Fusion DX", parsed.games.first().customTitle)
        assertTrue(parsed.games.first().isFavorite)
        assertEquals(7_200_000L, parsed.games.first().totalPlayTimeMs)
        assertEquals(SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY.storageKey, parsed.games.first().secondScreenMode)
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

        // Hide empty consoles leaves only populated visible systems (gba, nds; snes has only hidden game)
        val folders = LocalLibraryDomain.buildConsoleFolders(
            games = games,
            overrides = emptyMap(),
            query = "",
            hideEmptyConsoles = true,
            showHidden = false
        )
        assertEquals(setOf("gba", "nds"), folders.map { it.system.slug }.toSet())
        assertTrue(LocalLibraryDomain.countHiddenEmptyConsoles(games, hideEmptyConsoles = true, showHidden = false) > 0)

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
    fun fileNameSanitizers_blockTraversalAndMalformedSegments() {
        val romm = RommClient()
        assertEquals("Super Mario World (USA).sfc", romm.sanitizeRomFileName("Super Mario World (USA).sfc", 42))
        assertEquals("payload.bin", romm.sanitizeRomFileName("../../etc/payload.bin", 42))
        assertEquals("payload.bin", romm.sanitizeRomFileName("..\\..\\payload.bin", 42))
        assertEquals("rom_42.bin", romm.sanitizeRomFileName("..", 42))
        assertEquals("rom_42.bin", romm.sanitizeRomFileName("   ", 42))

        assertEquals("Chrono Trigger", KoreWorkspaceManager.romBaseName("Chrono Trigger.sfc"))
        assertEquals("game", KoreWorkspaceManager.romBaseName(".."))
        assertEquals("game", KoreWorkspaceManager.romBaseName("../.."))
        assertEquals("secret", KoreWorkspaceManager.romBaseName("../../secret.zip"))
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
