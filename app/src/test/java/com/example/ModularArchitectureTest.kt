package com.example

import android.view.KeyEvent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.outlined.Cast
import com.example.core.network.BoundedLruCache
import com.example.core.network.KoreNetworkProvider
import com.example.core.plugins.CompanionDeckMode
import com.example.core.plugins.CompanionDeckResolver
import com.example.core.plugins.GameSourceProvider
import com.example.core.plugins.GameSourceRegistry
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.core.plugins.KoreTabRegistry
import com.example.core.storage.KoreWorkspaceManager
import com.example.core.util.KoreFormatters
import com.example.data.launcher.DetectedRetroArchCore
import com.example.data.launcher.DetectedRetroArchInstall
import com.example.data.launcher.DetectedStandaloneEmulator
import com.example.data.launcher.EmulatorConfigJsonCodec
import com.example.data.launcher.EmulatorInventoryScanner
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.ResolutionSource
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.ScrapeProgress
import com.example.data.remote.UpdateCheckState
import com.example.feature.emulator.EmulatorManagerDomain
import com.example.feature.emulator.EmulatorManagerFilter
import com.example.feature.library.GameSortOrder
import com.example.feature.library.LocalLibraryDomain
import com.example.feature.settings.SettingsGuideCatalog
import com.example.feature.shell.ControllerInputRouter
import com.example.feature.shell.ControllerRouteDecision
import com.example.feature.shell.ControllerTapHoldTracker
import com.example.feature.shell.EdgeBarProgress
import com.example.feature.shell.PrimaryEdgeProgressResolver
import com.example.feature.shell.SettingsCategory
import com.example.feature.shell.TapHoldButton
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.system.SystemPermissionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Fast JVM unit tests covering the modularized KoreDS core infrastructure, plugin registries,
 * Local Library pure domain helpers, and hardware ControllerInputRouter.
 */
class ModularArchitectureTest {

    @Test
    fun networkProvider_sharesSingleConnectionPoolAndDispatcherAcrossClients() {
        val provider = KoreNetworkProvider()
        assertSame(provider.baseClient.connectionPool, provider.apiClient.connectionPool)
        assertSame(provider.baseClient.connectionPool, provider.scraperClient.connectionPool)
        assertSame(provider.baseClient.connectionPool, provider.downloadClient.connectionPool)

        assertSame(provider.baseClient.dispatcher, provider.apiClient.dispatcher)
        assertSame(provider.baseClient.dispatcher, provider.scraperClient.dispatcher)
        assertSame(provider.baseClient.dispatcher, provider.downloadClient.dispatcher)
    }

    @Test
    fun boundedLruCache_evictsLeastRecentlyUsedEntriesAndHonorsCapacity() {
        val cache = BoundedLruCache<String, Int>(maxEntries = 2)
        cache["a"] = 1
        cache["b"] = 2
        // Touch "a" so "b" becomes least recently used
        assertEquals(1, cache["a"])
        cache["c"] = 3

        assertEquals(2, cache.size)
        assertEquals(1, cache["a"])
        assertNull(cache["b"])
        assertEquals(3, cache["c"])

        cache.remove("a")
        assertEquals(1, cache.size)
        cache.clear()
        assertEquals(0, cache.size)
    }

    @Test
    fun formatBytes_formatsZeroKbMbAndGbConsistently() {
        assertEquals("0 B", KoreFormatters.formatBytes(0L))
        assertEquals("—", KoreFormatters.formatBytes(0L, zeroPlaceholder = "—"))
        assertEquals("512 KB", KoreFormatters.formatBytes(512L * 1024L))
        assertEquals("2.5 MB", KoreFormatters.formatBytes((2.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", KoreFormatters.formatBytes((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun tabRegistry_clampsTabsAtBoundariesHonorsOptionalVisibilityAndSupportsCustomRegistration() {
        val registry = KoreTabRegistry()
        assertEquals(
            listOf(
                KoreTab.HOME,
                KoreTab.LOCAL_LIBRARY,
                KoreTab.ANDROID_APPS,
                KoreTab.CLOUD_LIBRARY,
                KoreTab.RETRO_ACHIEVEMENTS,
                KoreTab.DOWNLOADS,
                KoreTab.SETTINGS
            ),
            registry.orderedTabs().map { it.tab }
        )
        assertEquals(KoreTab.LOCAL_LIBRARY, registry.cycleTab(KoreTab.HOME, 1))
        assertEquals(KoreTab.HOME, registry.cycleTab(KoreTab.HOME, -1))
        assertEquals(KoreTab.SETTINGS, registry.cycleTab(KoreTab.SETTINGS, 1))
        assertTrue(registry.cycleTabWithBoundary(KoreTab.HOME, -1).hitBoundary)
        assertTrue(registry.cycleTabWithBoundary(KoreTab.SETTINGS, 1).hitBoundary)
        assertFalse(registry.cycleTabWithBoundary(KoreTab.HOME, 1).hitBoundary)

        // Hiding optional Cloud & Trophies pages keeps Downloads visible and jumps Android -> Downloads
        val minimalVisible = registry.visibleTabs(showCloudPage = false, showTrophiesPage = false)
        assertEquals(
            listOf(
                KoreTab.HOME,
                KoreTab.LOCAL_LIBRARY,
                KoreTab.ANDROID_APPS,
                KoreTab.DOWNLOADS,
                KoreTab.SETTINGS
            ),
            minimalVisible.map { it.tab }
        )
        assertEquals(
            KoreTab.DOWNLOADS,
            registry.cycleTab(
                current = KoreTab.ANDROID_APPS,
                delta = 1,
                showCloudPage = false,
                showTrophiesPage = false
            )
        )

        // Register a future custom plugin tab descriptor without changing shell chrome
        registry.register(
            KoreTabDescriptor(
                id = "streaming",
                tab = KoreTab.CLOUD_LIBRARY,
                labelRes = R.string.tab_cloud_library,
                railLabel = "Stream",
                selectedIcon = Icons.Filled.Cast,
                unselectedIcon = Icons.Outlined.Cast,
                testTag = "tab_streaming"
            )
        )
        assertEquals(8, registry.orderedTabs().size)
    }

    @Test
    fun gameSourceRegistry_discoversFromActiveProvidersAndIsolatesFailures() = runBlocking {
        val sampleGame = sampleGameEntity(id = "stream::1", consoleSlug = "pc", title = "Hades II")
        val healthyProvider = object : GameSourceProvider {
            override val sourceId: String = "moonlight"
            override val displayName: String = "Moonlight Streaming"
            override suspend fun discoverGames(rootRomsPath: String): List<GameEntity> = listOf(sampleGame)
        }
        val failingProvider = object : GameSourceProvider {
            override val sourceId: String = "broken_source"
            override val displayName: String = "Broken Source"
            override suspend fun discoverGames(rootRomsPath: String): List<GameEntity> {
                error("Simulated transient provider error")
            }
        }
        val disabledProvider = object : GameSourceProvider {
            override val sourceId: String = "disabled_source"
            override val displayName: String = "Disabled"
            override fun isAvailable(): Boolean = false
            override suspend fun discoverGames(rootRomsPath: String): List<GameEntity> =
                listOf(sampleGameEntity(id = "disabled::1", consoleSlug = "pc", title = "Should Not Appear"))
        }

        val registry = GameSourceRegistry(listOf(healthyProvider, failingProvider, disabledProvider))
        assertEquals(2, registry.activeProviders().size)

        val discovered = registry.discoverAll("/storage/emulated/0/ROMs")
        assertEquals(1, discovered.size)
        assertEquals("Hades II", discovered.first().title)

        registry.unregister("moonlight")
        assertTrue(registry.discoverAll("/storage/emulated/0/ROMs").isEmpty())
    }

    @Test
    fun companionDeckResolver_resolvesAllContextModesAndOverlayPrecedence() {
        assertEquals(
            CompanionDeckMode.HOME,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.HOME,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.ANDROID_APP_INSPECTOR,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.HOME,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = true,
                forceLocalGameOverlay = false,
                hasHighlightedAndroidApp = true
            )
        )
        assertEquals(
            CompanionDeckMode.ANDROID_APPS,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.ANDROID_APPS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.ANDROID_APP_INSPECTOR,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.ANDROID_APPS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false,
                hasHighlightedAndroidApp = true
            )
        )
        assertEquals(
            CompanionDeckMode.DOWNLOADS,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.DOWNLOADS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.LOCAL_CONSOLE,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.LOCAL_LIBRARY,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.LOCAL_CONSOLE,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.LOCAL_LIBRARY,
                hasOpenLocalFolder = true,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.LOCAL_GAME,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.LOCAL_LIBRARY,
                hasOpenLocalFolder = true,
                hasHighlightedLocalGame = true,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.CLOUD,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.CLOUD_LIBRARY,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = true,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.RETRO_ACHIEVEMENTS,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.RETRO_ACHIEVEMENTS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false
            )
        )
        assertEquals(
            CompanionDeckMode.SETTINGS,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.SETTINGS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false
            )
        )
        // Overlay takes precedence even when browsing Settings, falling back to LOCAL_CONSOLE if no game highlighted
        assertEquals(
            CompanionDeckMode.LOCAL_GAME,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.SETTINGS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = true,
                forceLocalGameOverlay = true
            )
        )
        assertEquals(
            CompanionDeckMode.LOCAL_CONSOLE,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.SETTINGS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = true
            )
        )
    }

    @Test
    fun localLibraryDomain_computesStatsBuildsFoldersAndSortsGames() {
        val g1 = sampleGameEntity("nds::1", "nds", "Zelda Phantom Hourglass", size = 64_000_000L, playMs = 120_000L, lastPlayed = 200L, launches = 2)
        val g2 = sampleGameEntity("nds::2", "nds", "Advance Wars Dual Strike", size = 32_000_000L, playMs = 300_000L, lastPlayed = 500L, launches = 7)
        val g3 = sampleGameEntity("gba::1", "gba", "Metroid Fusion", size = 16_000_000L, playMs = 60_000L, lastPlayed = null, launches = 0)
        val pinnedAndroid = sampleGameEntity("android::com.test.game", "android", "Dead Cells", size = 0L).copy(
            filePath = "com.test.game",
            fileName = "com.test.game",
            isAndroidApp = true
        )
        val all = listOf(g1, g2, g3, pinnedAndroid)

        val stats = LocalLibraryDomain.computeStats(all)
        assertEquals(4, stats.totalGames)
        assertEquals(2, stats.populatedConsoles)
        assertEquals(112_000_000L, stats.totalRomBytes)
        assertEquals(480_000L, stats.totalPlayTimeMs)
        assertEquals(listOf("nds::2", "nds::1"), stats.recentGames.map { it.id })

        val folders = LocalLibraryDomain.buildConsoleFolders(
            games = all,
            overrides = mapOf("nds" to ConsoleOverrideEntity(consoleSlug = "nds", customCoverUri = "content://cover")),
            query = ""
        )
        // Pure retro Library: only populated retro consoles (excluding virtual "android") are ever shown
        assertEquals(2, folders.size)
        assertTrue(folders.all { it.gameCount > 0 && !it.system.isVirtualAndroid })
        assertEquals("content://cover", folders.first { it.system.slug == "nds" }.customCoverUri)

        val searchFolders = LocalLibraryDomain.buildConsoleFolders(all, emptyMap(), query = "gba")
        assertTrue(searchFolders.any { it.system.slug == "gba" })
        assertFalse(searchFolders.any { it.system.slug == "ps2" })

        val byTitle = LocalLibraryDomain.filterAndSortGames(all, "nds", "", GameSortOrder.TITLE)
        assertEquals(listOf("nds::2", "nds::1"), byTitle.map { it.id })

        val byRecent = LocalLibraryDomain.filterAndSortGames(all, "nds", "", GameSortOrder.RECENTLY_PLAYED)
        assertEquals(listOf("nds::2", "nds::1"), byRecent.map { it.id })

        val byMostPlayed = LocalLibraryDomain.filterAndSortGames(all, "nds", "", GameSortOrder.MOST_PLAYED)
        assertEquals(listOf("nds::2", "nds::1"), byMostPlayed.map { it.id })

        val filtered = LocalLibraryDomain.filterAndSortGames(all, "nds", "zelda", GameSortOrder.TITLE)
        assertEquals(listOf("nds::1"), filtered.map { it.id })
    }

    @Test
    fun controllerInputRouter_handlesPadTestCaptureShoulderTabsAndNintendoXboxMapping() {
        var padKeyCaptured: Pair<Int, Boolean>? = null
        var cycledDelta = 0
        var backCalled = false

        // 1. Pad Test capture in Settings intercepts L1 without cycling tabs
        val padDecision = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_L1,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.SETTINGS,
            isPadTestCapturing = true,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { k, d -> padKeyCaptured = k to d },
            onCycleTab = { cycledDelta += it },
            onBackAction = { backCalled = true; true }
        )
        assertEquals(ControllerRouteDecision.Consumed, padDecision)
        assertEquals(KeyEvent.KEYCODE_BUTTON_L1 to true, padKeyCaptured)
        assertEquals(0, cycledDelta)

        // 2. L1/R1 tab cycling outside Pad Test
        val r1Decision = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_R1,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.LOCAL_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = { cycledDelta += it },
            onBackAction = { false }
        )
        assertEquals(ControllerRouteDecision.Consumed, r1Decision)
        assertEquals(1, cycledDelta)

        // 3. Nintendo layout: B synthesizes DPAD_CENTER confirm, A triggers back
        val nintendoB = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.LOCAL_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false }
        )
        assertEquals(ControllerRouteDecision.SynthesizeConfirm, nintendoB)

        val nintendoA = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_A,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.CLOUD_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { backCalled = true; true }
        )
        assertEquals(ControllerRouteDecision.Consumed, nintendoA)
        assertTrue(backCalled)

        // 4. Xbox layout: B triggers back
        var xboxBack = false
        val xboxB = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.SETTINGS,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.XBOX,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { xboxBack = true; true }
        )
        assertEquals(ControllerRouteDecision.Consumed, xboxB)
        assertTrue(xboxBack)

        // 4b. AYN layout matches Nintendo mapping
        val aynB = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.LOCAL_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.AYN,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false }
        )
        assertEquals(ControllerRouteDecision.SynthesizeConfirm, aynB)
        var aynBack = false
        val aynA = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_A,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.CLOUD_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.AYN,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { aynBack = true; true }
        )
        assertEquals(ControllerRouteDecision.Consumed, aynA)
        assertTrue(aynBack)

        // 5. Text editing bypasses L1/R1 & A/B navigation
        val editingDecision = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_L1,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.LOCAL_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = true,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = { cycledDelta += 99 },
            onBackAction = { false }
        )
        assertEquals(ControllerRouteDecision.PassThrough, editingDecision)
        assertEquals(1, cycledDelta)
    }

    @Test
    fun primaryEdgeProgressResolver_mapsTopCyanAndStackedBottomGreenAndLavenderBars() {
        // 1. Idle state hides all edge bars
        val idle = PrimaryEdgeProgressResolver.resolve(
            isScanning = false,
            scrapeProgress = ScrapeProgress(),
            downloads = emptyList(),
            updateCheckState = UpdateCheckState.Idle,
            apkDownloadState = ApkUpdateDownloadState.Idle
        )
        assertFalse(idle.hasAnyActive)
        assertEquals(EdgeBarProgress.Hidden, idle.topSystemBar)
        assertEquals(EdgeBarProgress.Hidden, idle.bottomDownloadBar)
        assertEquals(EdgeBarProgress.Hidden, idle.bottomScrapeBar)

        // 2. Library scan and update checking drive top cyan indeterminate bar
        val scanning = PrimaryEdgeProgressResolver.resolve(
            isScanning = true,
            scrapeProgress = ScrapeProgress(),
            downloads = emptyList(),
            updateCheckState = UpdateCheckState.Idle,
            apkDownloadState = ApkUpdateDownloadState.Idle
        )
        assertEquals(EdgeBarProgress.Indeterminate, scanning.topSystemBar)

        val checkingUpdate = PrimaryEdgeProgressResolver.resolve(
            isScanning = false,
            scrapeProgress = ScrapeProgress(),
            downloads = emptyList(),
            updateCheckState = UpdateCheckState.Checking,
            apkDownloadState = ApkUpdateDownloadState.Idle
        )
        assertEquals(EdgeBarProgress.Indeterminate, checkingUpdate.topSystemBar)

        // 3. Simultaneous APK download (top determinate cyan), ROM download (bottom green), and scraping (bottom light purple)
        val allActive = PrimaryEdgeProgressResolver.resolve(
            isScanning = true,
            scrapeProgress = ScrapeProgress(isScraping = true, completed = 3, total = 10, hits = 2),
            downloads = listOf(
                RommDownloadTask(
                    romId = 42,
                    title = "Chrono Trigger",
                    fileName = "Chrono Trigger.nds",
                    consoleSlug = "nds",
                    downloadedBytes = 250L,
                    totalBytes = 1000L,
                    status = DownloadStatus.DOWNLOADING
                )
            ),
            updateCheckState = UpdateCheckState.Idle,
            apkDownloadState = ApkUpdateDownloadState.Downloading(
                tagName = "v1.2.0-rc1",
                fileName = "KoreDS.apk",
                downloadedBytes = 600L,
                totalBytes = 1000L
            )
        )
        assertTrue(allActive.hasAnyActive)
        assertEquals(EdgeBarProgress.Determinate(0.6f), allActive.topSystemBar)
        assertEquals(EdgeBarProgress.Determinate(0.25f), allActive.bottomDownloadBar)
        assertEquals(EdgeBarProgress.Determinate(0.3f), allActive.bottomScrapeBar)

        // 4. Queued ROM download or unknown byte total renders indeterminate green bottom bar
        val queued = PrimaryEdgeProgressResolver.resolve(
            isScanning = false,
            scrapeProgress = ScrapeProgress(),
            downloads = listOf(
                RommDownloadTask(
                    romId = 7,
                    title = "Metroid Zero Mission",
                    fileName = "mzm.gba",
                    consoleSlug = "gba",
                    status = DownloadStatus.QUEUED
                )
            ),
            updateCheckState = UpdateCheckState.Idle,
            apkDownloadState = ApkUpdateDownloadState.Idle
        )
        assertEquals(EdgeBarProgress.Indeterminate, queued.bottomDownloadBar)
        assertEquals(EdgeBarProgress.Hidden, queued.bottomScrapeBar)
    }

    @Test
    fun consoleCatalog_usesEsdeFolderNamesAndRecognizesLegacySlugs() {
        assertEquals("n3ds", ConsoleCatalog.esdeFolderNameFor("3ds"))
        assertEquals("dreamcast", ConsoleCatalog.esdeFolderNameFor("dc"))
        assertEquals("megadrive", ConsoleCatalog.esdeFolderNameFor("md"))
        assertEquals("nds", ConsoleCatalog.esdeFolderNameFor("nds"))
        assertEquals("gc", ConsoleCatalog.esdeFolderNameFor("gc"))
        assertEquals("psx", ConsoleCatalog.esdeFolderNameFor("psx"))

        // Scanning recognizes both ES-DE standard and legacy short folder names
        assertEquals("3ds", ConsoleCatalog.findByFolderOrRommSlug("n3ds")?.slug)
        assertEquals("3ds", ConsoleCatalog.findByFolderOrRommSlug("3ds")?.slug)
        assertEquals("dc", ConsoleCatalog.findByFolderOrRommSlug("dreamcast")?.slug)
        assertEquals("dc", ConsoleCatalog.findByFolderOrRommSlug("dc")?.slug)
        assertEquals("md", ConsoleCatalog.findByFolderOrRommSlug("megadrive")?.slug)
        assertEquals("md", ConsoleCatalog.findByFolderOrRommSlug("md")?.slug)
        assertTrue(ConsoleCatalog.supportedRomSystems.none { it.isVirtualAndroid })
    }

    @Test
    fun koreWorkspaceManager_createsFullEsdeTreeWithNomediaAndIsIdempotent() = runBlocking {
        val tempDir = Files.createTempDirectory("koreds_ws_full").toFile()
        try {
            val root = File(tempDir, "KoreDS")
            val roms = File(root, "ROMs")
            val media = File(root, "downloaded_media")

            val firstReport = KoreWorkspaceManager.createFullWorkspace(
                workspaceRootPath = root.absolutePath,
                effectiveRomsPath = roms.absolutePath,
                effectiveMediaPath = media.absolutePath
            ).getOrThrow()

            val expectedSystems = ConsoleCatalog.supportedRomSystems
            assertEquals(expectedSystems.size, firstReport.romFoldersCreated)
            assertTrue(firstReport.foldersCreated > expectedSystems.size)

            // Verify ES-DE folder names created in ROMs and full 10 ES-DE media subfolders created in downloaded_media
            assertTrue(File(roms, "n3ds").isDirectory)
            assertTrue(File(roms, "dreamcast").isDirectory)
            assertTrue(File(roms, "megadrive").isDirectory)
            assertFalse(File(roms, ".nomedia").exists())

            for (sub in KoreWorkspaceManager.ESDE_MEDIA_SUBFOLDERS) {
                assertTrue("Expected media subfolder $sub for n3ds", File(media, "n3ds/$sub").isDirectory)
            }
            assertTrue(File(media, ".nomedia").isFile)
            assertTrue(File(root, "console_covers/.nomedia").isFile)
            assertTrue(File(root, "updates/.nomedia").isFile)

            val status = KoreWorkspaceManager.inspectStatus(
                workspaceRootPath = root.absolutePath,
                effectiveRomsPath = roms.absolutePath,
                effectiveMediaPath = media.absolutePath
            )
            assertTrue(status.isFullyInitialized)
            assertEquals(expectedSystems.size, status.esdeRomFoldersCount)
            assertEquals(expectedSystems.size, status.esdeMediaFoldersCount)

            // Idempotent re-run creates 0 additional folders
            val secondReport = KoreWorkspaceManager.createFullWorkspace(
                workspaceRootPath = root.absolutePath,
                effectiveRomsPath = roms.absolutePath,
                effectiveMediaPath = media.absolutePath
            ).getOrThrow()
            assertEquals(0, secondReport.foldersCreated)
            assertEquals(0, secondReport.romFoldersCreated)
            assertEquals(0, secondReport.mediaFoldersCreated)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun koreWorkspaceManager_independentCreatorsAndEsdeMediaFallbacksWork() = runBlocking {
        val tempDir = Files.createTempDirectory("koreds_ws_custom").toFile()
        try {
            val customRoms = File(tempDir, "sd_roms")
            val customMedia = File(tempDir, "sd_esde_media")

            val romsCreated = KoreWorkspaceManager.createEsdeRomFolders(customRoms.absolutePath).getOrThrow()
            assertEquals(ConsoleCatalog.supportedRomSystems.size + 1, romsCreated)
            assertEquals(0, KoreWorkspaceManager.createEsdeRomFolders(customRoms.absolutePath).getOrThrow())

            val mediaCreated = KoreWorkspaceManager.createEsdeMediaFolders(customMedia.absolutePath).getOrThrow()
            assertTrue(mediaCreated >= ConsoleCatalog.supportedRomSystems.size * KoreWorkspaceManager.ESDE_MEDIA_SUBFOLDERS.size)
            assertEquals(0, KoreWorkspaceManager.createEsdeMediaFolders(customMedia.absolutePath).getOrThrow())

            // Legacy ROM directory resolution respects existing legacy folder if ES-DE folder doesn't exist
            val legacyRoot = File(tempDir, "legacy_roms").apply { mkdirs() }
            val legacy3ds = File(legacyRoot, "3ds").apply { mkdirs() }
            assertEquals(legacy3ds.absolutePath, KoreWorkspaceManager.resolveRomConsoleDir(legacyRoot.absolutePath, "3ds").absolutePath)
            assertEquals(File(legacyRoot, "dreamcast").absolutePath, KoreWorkspaceManager.resolveRomConsoleDir(legacyRoot.absolutePath, "dc").absolutePath)

            // ES-DE media discovery: covers > miximages and titlescreens > screenshots using exact ROM base name
            val romName = "Chrono Trigger (USA).nds"
            assertEquals("Chrono Trigger (USA)", KoreWorkspaceManager.romBaseName(romName))

            val mixFile = File(customMedia, "nds/miximages/Chrono Trigger (USA).png").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val shotFile = File(customMedia, "nds/screenshots/Chrono Trigger (USA).jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }

            assertEquals(mixFile.absolutePath, KoreWorkspaceManager.resolveExistingEsdeBoxart(customMedia.absolutePath, "nds", romName))
            assertEquals(shotFile.absolutePath, KoreWorkspaceManager.resolveExistingEsdeTitleScreen(customMedia.absolutePath, "nds", romName))

            val coverFile = File(customMedia, "nds/covers/Chrono Trigger (USA).png").apply { writeBytes(byteArrayOf(7, 8, 9)) }
            val titleFile = File(customMedia, "nds/titlescreens/Chrono Trigger (USA).png").apply { writeBytes(byteArrayOf(10, 11, 12)) }

            assertEquals(coverFile.absolutePath, KoreWorkspaceManager.resolveExistingEsdeBoxart(customMedia.absolutePath, "nds", romName))
            assertEquals(titleFile.absolutePath, KoreWorkspaceManager.resolveExistingEsdeTitleScreen(customMedia.absolutePath, "nds", romName))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun userSettings_effectiveRomsAndMediaPathsHonorUnifiedRootAndIndependentOverrides() {
        val base = UserSettings(
            rootRomsPath = "/storage/SDCARD/MyRoms",
            buttonLayout = FaceButtonLayout.NINTENDO,
            focusHapticsEnabled = true,
            rommBaseUrl = "",
            rommAuthMode = RommAuthMode.OAUTH,
            rommUsername = "",
            rommAccessToken = "",
            rommApiToken = "",
            raUsername = "",
            raApiKey = "",
            workspaceRootPath = "/storage/emulated/0/KoreDS",
            useCustomRomsPath = false,
            useCustomMediaPath = false,
            customMediaPath = "/storage/SDCARD/ES-DE/downloaded_media"
        )

        // Default unified root mode
        assertEquals("/storage/emulated/0/KoreDS/ROMs", base.effectiveRomsPath)
        assertEquals("/storage/emulated/0/KoreDS/downloaded_media", base.effectiveMediaPath)
        assertEquals("/storage/emulated/0/KoreDS/console_covers", base.consoleCoversPath)
        assertEquals("/storage/emulated/0/KoreDS/updates", base.updatesPath)

        // Independent custom ROMs override only
        val customRomsOnly = base.copy(useCustomRomsPath = true)
        assertEquals("/storage/SDCARD/MyRoms", customRomsOnly.effectiveRomsPath)
        assertEquals("/storage/emulated/0/KoreDS/downloaded_media", customRomsOnly.effectiveMediaPath)

        // Independent custom Media override only
        val customMediaOnly = base.copy(useCustomMediaPath = true)
        assertEquals("/storage/emulated/0/KoreDS/ROMs", customMediaOnly.effectiveRomsPath)
        assertEquals("/storage/SDCARD/ES-DE/downloaded_media", customMediaOnly.effectiveMediaPath)
    }

    @Test
    fun smartEmulatorResolver_ranksPerSystemAndAdaptsToZipExtensionsAndMultiDiscM3u() {
        val ra64 = ConsoleCatalog.retroArchVariants.first { it.packageName == "com.retroarch.aarch64" }
        val mgbaPreset = ConsoleCatalog.findPresetById("ra_mgba")!!
        val pizzaGba = ConsoleCatalog.findPresetById("pizzaboy_a")!!
        val azahar = ConsoleCatalog.findPresetById("azahar")!!
        val raCitra = ConsoleCatalog.findPresetById("ra_citra")!!
        val flycast = ConsoleCatalog.findPresetById("flycast")!!
        val redream = ConsoleCatalog.findPresetById("redream")!!

        val inventory = EmulatorInventorySnapshot(
            installedRetroArch = listOf(
                DetectedRetroArchInstall(
                    variant = ra64,
                    configFilePath = "/storage/emulated/0/RetroArch/retroarch.cfg",
                    coreDirectoryPath = null,
                    infoDirectoryPath = null
                )
            ),
            detectedCores = listOf(
                DetectedRetroArchCore(
                    coreFileName = mgbaPreset.retroArchCoreName!!,
                    displayName = mgbaPreset.displayName,
                    presetId = mgbaPreset.id,
                    consoleSlugs = mgbaPreset.consoleSlugs,
                    source = "playlists/GBA.lpl",
                    retroArchPackage = ra64.packageName
                ),
                DetectedRetroArchCore(
                    coreFileName = raCitra.retroArchCoreName!!,
                    displayName = raCitra.displayName,
                    presetId = raCitra.id,
                    consoleSlugs = raCitra.consoleSlugs,
                    source = "config/Citra",
                    retroArchPackage = ra64.packageName
                )
            ),
            installedStandalone = listOf(
                DetectedStandaloneEmulator(pizzaGba, pizzaGba.packageName, "Pizza Boy A"),
                DetectedStandaloneEmulator(azahar, azahar.packageName, "Azahar"),
                DetectedStandaloneEmulator(flycast, flycast.packageName, "Flycast"),
                DetectedStandaloneEmulator(redream, redream.packageName, "Redream")
            ),
            scannedAtMs = 1000L
        )

        // GBA: detected RetroArch mGBA core wins Smart Auto-Match over standalone Pizza Boy
        val gbaConsoleMatch = SmartEmulatorResolver.resolveForConsole("gba", null, inventory)
        assertEquals("ra_mgba", gbaConsoleMatch.preset?.id)
        assertEquals(ResolutionSource.SMART_AUTO_MATCH, gbaConsoleMatch.resolutionSource)

        // Real ZIP archive inspection detects inner .gba file
        val tempZip = File.createTempFile("koreds_metroid", ".zip")
        try {
            ZipOutputStream(FileOutputStream(tempZip)).use { zos ->
                zos.putNextEntry(ZipEntry("readme.txt"))
                zos.write("info".toByteArray())
                zos.closeEntry()
                zos.putNextEntry(ZipEntry("Metroid Fusion (USA).gba"))
                zos.write(byteArrayOf(1, 2, 3, 4))
                zos.closeEntry()
            }
            val inspected = SmartEmulatorResolver.inspectRomFile(tempZip.name, tempZip.absolutePath)
            assertEquals("zip", inspected.outerExtension)
            assertEquals("gba", inspected.innerZipExtension)
            assertEquals("gba", inspected.effectiveExtension)
        } finally {
            tempZip.delete()
        }

        // 3DS .cia prefers Azahar standalone over RA Citra
        val ciaGame = sampleGameEntity("3ds_1", "3ds", "Fire Emblem").copy(fileName = "Fire Emblem.cia")
        val resolved3ds = SmartEmulatorResolver.resolveForGame(ciaGame, null, inventory)
        assertEquals("azahar", resolved3ds.preset?.id)
        assertTrue(resolved3ds.releasesSecondScreen)

        // Dreamcast .m3u multi-disc playlist prefers Flycast (.m3u capable) over Redream
        val m3uGame = sampleGameEntity("dc_1", "dc", "Shenmue").copy(fileName = "Shenmue.m3u")
        val resolvedDc = SmartEmulatorResolver.resolveForGame(m3uGame, null, inventory)
        assertEquals("flycast", resolvedDc.preset?.id)
        assertTrue(resolvedDc.matchReason.contains(".m3u"))
    }

    @Test
    fun smartEmulatorResolver_enforcesOverridePrecedenceFallbackAndSecondScreenPolicy() {
        val dolphin = ConsoleCatalog.findPresetById("dolphin")!!
        val melonds = ConsoleCatalog.findPresetById("melonds")!!

        val inventory = EmulatorInventorySnapshot(
            installedStandalone = listOf(
                DetectedStandaloneEmulator(dolphin, dolphin.packageName, "Dolphin"),
                DetectedStandaloneEmulator(melonds, melonds.packageName, "melonDS")
            ),
            scannedAtMs = 1000L
        )

        // Locked Per-Console override for NDS pointing to uninstalled DraStic falls back automatically to installed melonDS
        val missingDrasticConsoleOv = ConsoleOverrideEntity(
            consoleSlug = "nds",
            preferredPresetId = "drastic",
            secondScreenMode = SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY.storageKey
        )
        val fallbackNds = SmartEmulatorResolver.resolveForConsole("nds", missingDrasticConsoleOv, inventory)
        assertEquals("melonds", fallbackNds.preset?.id)
        assertTrue(fallbackNds.usedFallback)
        assertEquals(ResolutionSource.AUTO_FALLBACK, fallbackNds.resolutionSource)
        // Explicit user 2nd-screen policy overrides DS native release default
        assertFalse(fallbackNds.releasesSecondScreen)

        // Per-Game override beats Per-Console override when installed
        val gameWithCustomApp = sampleGameEntity("gc_1", "gc", "Wind Waker").copy(
            emulatorOverridePresetId = "dolphin",
            emulatorOverridePackage = dolphin.packageName
        )
        val consoleOv = ConsoleOverrideEntity(
            consoleSlug = "gc",
            customEmulatorPackage = "com.uninstalled.fork"
        )
        val resolvedGame = SmartEmulatorResolver.resolveForGame(gameWithCustomApp, consoleOv, inventory)
        assertEquals(ResolutionSource.PER_GAME_OVERRIDE, resolvedGame.resolutionSource)
        assertEquals("dolphin", resolvedGame.preset?.id)
    }

    @Test
    fun emulatorInventoryScanner_discoversRetroArchCoresFromNonRootSignals() {
        val tempDir = Files.createTempDirectory("koreds_ra_signals").toFile()
        try {
            File(tempDir, "retroarch.cfg").writeText(
                """
                libretro_directory = "${File(tempDir, "cores").absolutePath}"
                libretro_info_path = "${File(tempDir, "info").absolutePath}"
                """.trimIndent()
            )
            File(tempDir, "cores").apply { mkdirs() }
            File(tempDir, "cores/mgba_libretro_android.so").writeBytes(byteArrayOf(0x7F))

            File(tempDir, "playlists").apply { mkdirs() }
            File(tempDir, "playlists/SNES.lpl").writeText(
                """
                {
                  "version": "1.5",
                  "default_core_path": "/data/user/0/com.retroarch.aarch64/cores/snes9x_libretro_android.so",
                  "items": []
                }
                """.trimIndent()
            )

            File(tempDir, "config/SwanStation").mkdirs()
            File(tempDir, "info").apply { mkdirs() }
            File(tempDir, "info/mgba_libretro.info").writeText("display_name = \"Nintendo - Game Boy Advance (mGBA)\"")

            val ra64 = ConsoleCatalog.retroArchVariants.first { it.packageName == "com.retroarch.aarch64" }
            val discovered = EmulatorInventoryScanner.scanRetroArchDirectories(
                variant = ra64,
                searchRoots = listOf(tempDir)
            )
            val coreNames = discovered.cores.map { it.coreFileName }.toSet()
            assertTrue("Expected mgba core", "mgba_libretro_android.so" in coreNames)
            assertTrue("Expected snes9x core from playlist", "snes9x_libretro_android.so" in coreNames)
            assertTrue("Expected swanstation core from config dir", "swanstation_libretro_android.so" in coreNames)
            assertNotNull(discovered.install.configFilePath)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun emulatorConfigJsonCodec_roundTripsWorkspaceConfigFile() = runBlocking {
        val tempRoot = Files.createTempDirectory("koreds_emu_json").toFile()
        try {
            val consoleOverrides = listOf(
                ConsoleOverrideEntity(
                    consoleSlug = "gba",
                    preferredPresetId = "ra_mgba",
                    preferredRetroArchCore = "mgba_libretro_android.so",
                    preferredRetroArchPackage = "com.retroarch.aarch64",
                    secondScreenMode = SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY.storageKey
                )
            )
            val games = listOf(
                sampleGameEntity("psx_1", "psx", "Metal Gear Solid").copy(
                    fileName = "Metal Gear Solid.m3u",
                    emulatorOverridePresetId = "duckstation",
                    emulatorOverridePackage = "com.github.stenzek.duckstation"
                )
            )

            val exportedFile = EmulatorConfigJsonCodec.exportToWorkspace(
                workspaceRootPath = tempRoot.absolutePath,
                consoleOverrides = consoleOverrides,
                gamesWithOverrides = games
            ).getOrThrow()
            assertTrue(exportedFile.isFile)
            assertEquals("emulators.json", exportedFile.name)

            val imported = EmulatorConfigJsonCodec.importFromWorkspace(tempRoot.absolutePath).getOrThrow()
            assertEquals(1, imported.consoleRules.size)
            assertEquals("gba", imported.consoleRules.first().consoleSlug)
            assertEquals("mgba_libretro_android.so", imported.consoleRules.first().preferredRetroArchCore)
            assertEquals(SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY.storageKey, imported.consoleRules.first().secondScreenMode)

            assertEquals(1, imported.gameRules.size)
            assertEquals("Metal Gear Solid.m3u", imported.gameRules.first().fileName)
            assertEquals("duckstation", imported.gameRules.first().emulatorOverridePresetId)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun emulatorManagerDomain_groupsByManufacturerFiltersAndWrapsIndices() {
        val games = listOf(
            sampleGameEntity("gba_1", "gba", "Golden Sun"),
            sampleGameEntity("ps2_1", "ps2", "Shadow of the Colossus").copy(
                emulatorOverridePresetId = "nethersx2"
            )
        )
        val nethersx2 = ConsoleCatalog.findPresetById("nethersx2")!!
        val inventory = EmulatorInventorySnapshot(
            installedStandalone = listOf(
                DetectedStandaloneEmulator(nethersx2, nethersx2.packageName, "NetherSX2")
            ),
            scannedAtMs = 1L
        )
        val allRows = EmulatorManagerDomain.buildAllConsoleRows(games, emptyMap(), inventory)
        assertEquals(2, allRows.size)
        assertEquals(setOf("gba", "ps2"), allRows.map { it.system.slug }.toSet())

        val sections = EmulatorManagerDomain.groupByManufacturer(allRows)
        assertEquals(listOf("Nintendo", "Sony"), sections.map { it.manufacturer })

        assertEquals(2, EmulatorManagerDomain.filterRows(allRows, EmulatorManagerFilter.ALL).size)
        assertEquals(1, EmulatorManagerDomain.filterRows(allRows, EmulatorManagerFilter.MANUAL_OVERRIDES).size)
        assertTrue(EmulatorManagerDomain.filterRows(allRows, EmulatorManagerFilter.NEEDS_EMULATOR).none { it.system.slug == "ps2" })

        assertEquals(EmulatorManagerFilter.NEEDS_EMULATOR, EmulatorManagerDomain.cycleFilter(EmulatorManagerFilter.ALL, 1))
        assertEquals(EmulatorManagerFilter.MANUAL_OVERRIDES, EmulatorManagerDomain.cycleFilter(EmulatorManagerFilter.ALL, -1))
        assertEquals(17, EmulatorManagerDomain.wrapIndex(0, -1, 18))
        assertEquals(0, EmulatorManagerDomain.wrapIndex(17, 1, 18))
    }

    @Test
    fun controllerInputRouter_enforcesRootBackGuardAndManagerShortcuts() {
        var backCalls = 0
        // Root Back Guard: even when onBackAction returns false, Xbox B, Nintendo A, and KEYCODE_BACK MUST return Consumed
        val xboxBDown = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.LOCAL_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.XBOX,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { backCalls++; false }
        )
        assertSame(ControllerRouteDecision.Consumed, xboxBDown)
        assertEquals(1, backCalls)

        val xboxBUp = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_B,
            action = KeyEvent.ACTION_UP,
            repeatCount = 0,
            currentTab = KoreTab.LOCAL_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.XBOX,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false }
        )
        assertSame(ControllerRouteDecision.Consumed, xboxBUp)

        val systemBack = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BACK,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.LOCAL_LIBRARY,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false }
        )
        assertSame(ControllerRouteDecision.Consumed, systemBack)

        // Emulator Manager L2/R2/X/Y/Start shortcuts & CompanionDeckResolver EMULATOR_MANAGER routing
        var l2Count = 0
        var r2Count = 0
        var xCount = 0
        var yCount = 0
        var startCount = 0

        listOf(
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_START
        ).forEach { key ->
            val res = ControllerInputRouter.routeKeyEvent(
                keyCode = key,
                action = KeyEvent.ACTION_DOWN,
                repeatCount = 0,
                currentTab = KoreTab.SETTINGS,
                isPadTestCapturing = false,
                isTextEditing = false,
                buttonLayout = FaceButtonLayout.NINTENDO,
                onPadTestKey = { _, _ -> },
                onCycleTab = {},
                onBackAction = { true },
                isEmulatorManagerOpen = true,
                onTriggerL2 = { l2Count++ },
                onTriggerR2 = { r2Count++ },
                onButtonX = { xCount++ },
                onButtonY = { yCount++ },
                onButtonStart = { startCount++ }
            )
            assertSame(ControllerRouteDecision.Consumed, res)
        }
        assertEquals(1, l2Count)
        assertEquals(1, r2Count)
        assertEquals(1, xCount)
        assertEquals(1, yCount)
        assertEquals(1, startCount)

        assertEquals(
            CompanionDeckMode.EMULATOR_MANAGER,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.SETTINGS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false,
                isEmulatorManagerOpen = true
            )
        )

        // KEYCODE_HOME jumps directly to Home page via onHomeKey
        var homeJumped = 0
        val homeRes = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_HOME,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.SETTINGS,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { false },
            onHomeKey = { homeJumped++; true }
        )
        assertSame(ControllerRouteDecision.Consumed, homeRes)
        assertEquals(1, homeJumped)
    }

    @Test
    fun controllerTapHoldTracker_distinguishesHoldFromQuickTapAndSupportsCancelAll() = runBlocking {
        val taps = mutableListOf<TapHoldButton>()
        val holds = mutableListOf<TapHoldButton>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val tracker = ControllerTapHoldTracker(
                scope = scope,
                holdThresholdMs = 80L,
                onTap = { taps.add(it) },
                onHold = { holds.add(it) }
            )

            // 1. Quick release before threshold -> fires onTap only
            tracker.onButtonDown(TapHoldButton.SEMANTIC_Y)
            kotlinx.coroutines.delay(20L)
            tracker.onButtonUp(TapHoldButton.SEMANTIC_Y)
            assertEquals(listOf(TapHoldButton.SEMANTIC_Y), taps)
            assertTrue(holds.isEmpty())

            // 2. Holding past threshold -> fires onHold and suppresses onTap on release
            tracker.onButtonDown(TapHoldButton.SEMANTIC_X)
            kotlinx.coroutines.delay(130L)
            tracker.onButtonUp(TapHoldButton.SEMANTIC_X)
            assertEquals(listOf(TapHoldButton.SEMANTIC_Y), taps)
            assertEquals(listOf(TapHoldButton.SEMANTIC_X), holds)

            // 3. cancelAll() cancels pending hold and prevents both onHold and onTap
            tracker.onButtonDown(TapHoldButton.START)
            kotlinx.coroutines.delay(20L)
            tracker.cancelAll()
            kotlinx.coroutines.delay(110L)
            tracker.onButtonUp(TapHoldButton.START)
            assertEquals(listOf(TapHoldButton.SEMANTIC_Y), taps)
            assertEquals(listOf(TapHoldButton.SEMANTIC_X), holds)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun settingsGuideCatalog_resolvesDescriptionsForAllCategoriesAndKeyRows() {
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
            raApiKey = ""
        )
        val perms = SystemPermissionState()

        assertEquals(10, SettingsCategory.entries.size)
        for (category in SettingsCategory.entries) {
            val overview = SettingsGuideCatalog.resolve(
                activeCategory = category,
                focusedRowId = null,
                settings = settings,
                permissionState = perms,
                isControllerTesting = false
            )
            assertTrue("Category ${category.name} title must be non-blank", overview.title.isNotBlank())
            assertTrue("Category ${category.name} description must be non-blank", overview.description.isNotBlank())
        }

        val keyRows = listOf(
            SettingsCategory.DISPLAY to "immersive_mode",
            SettingsCategory.DISPLAY to "display_mode",
            SettingsCategory.DISPLAY to "swap_screens",
            SettingsCategory.HOME_HUB to "show_cloud_page",
            SettingsCategory.CONTROLLER to "face_layout",
            SettingsCategory.CONTROLLER to "swap_ab_signals",
            SettingsCategory.CONTROLLER to "controller_tester",
            SettingsCategory.EMULATORS to "open_emulator_manager",
            SettingsCategory.BACKUP_MAINTENANCE to "full_backup_json",
            SettingsCategory.UPDATES_ABOUT to "check_updates"
        )
        keyRows.forEach { (cat, rowId) ->
            val entry = SettingsGuideCatalog.resolve(
                activeCategory = cat,
                focusedRowId = rowId,
                settings = settings,
                permissionState = perms,
                isControllerTesting = false
            )
            assertTrue("Row $rowId title must be non-blank", entry.title.isNotBlank())
            assertTrue("Row $rowId description must be non-blank", entry.description.isNotBlank())
            assertNotNull("Row $rowId should report live currentValue", entry.currentValue)
        }
    }

    @Test
    fun controllerInputRouter_trapsQuickBladeAndRoutesTapHoldUpEvents() {
        var tabCycles = 0
        var startDown = 0
        var startUp = 0
        var yDown = 0
        var yUp = 0
        var xDown = 0
        var xUp = 0

        // When Quick Settings Blade is open, R1 is consumed without cycling top-level tabs
        val trappedR1 = ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_R1,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.HOME,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = { tabCycles++ },
            onBackAction = { true },
            isQuickBladeOpen = true
        )
        assertSame(ControllerRouteDecision.Consumed, trappedR1)
        assertEquals(0, tabCycles)

        // START DOWN + UP both route cleanly while Quick Settings Blade is open
        ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_START,
            action = KeyEvent.ACTION_DOWN,
            repeatCount = 0,
            currentTab = KoreTab.HOME,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { true },
            isQuickBladeOpen = true,
            onButtonStart = { startDown++ },
            onButtonStartUp = { startUp++ }
        )
        ControllerInputRouter.routeKeyEvent(
            keyCode = KeyEvent.KEYCODE_BUTTON_START,
            action = KeyEvent.ACTION_UP,
            repeatCount = 0,
            currentTab = KoreTab.HOME,
            isPadTestCapturing = false,
            isTextEditing = false,
            buttonLayout = FaceButtonLayout.NINTENDO,
            onPadTestKey = { _, _ -> },
            onCycleTab = {},
            onBackAction = { true },
            isQuickBladeOpen = true,
            onButtonStart = { startDown++ },
            onButtonStartUp = { startUp++ }
        )
        assertEquals(1, startDown)
        assertEquals(1, startUp)

        // X and Y DOWN/UP both dispatch cleanly for Tap/Hold tracking
        listOf(KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y).forEach { key ->
            listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { act ->
                val decision = ControllerInputRouter.routeKeyEvent(
                    keyCode = key,
                    action = act,
                    repeatCount = 0,
                    currentTab = KoreTab.LOCAL_LIBRARY,
                    isPadTestCapturing = false,
                    isTextEditing = false,
                    buttonLayout = FaceButtonLayout.NINTENDO,
                    onPadTestKey = { _, _ -> },
                    onCycleTab = {},
                    onBackAction = { true },
                    isPageActionShortcutsEnabled = true,
                    onButtonX = { xDown++ },
                    onButtonXUp = { xUp++ },
                    onButtonY = { yDown++ },
                    onButtonYUp = { yUp++ }
                )
                assertSame(ControllerRouteDecision.Consumed, decision)
            }
        }
        assertEquals(1, xDown)
        assertEquals(1, xUp)
        assertEquals(1, yDown)
        assertEquals(1, yUp)
    }

    private fun sampleGameEntity(
        id: String,
        consoleSlug: String,
        title: String,
        size: Long = 1024L,
        playMs: Long = 0L,
        lastPlayed: Long? = null,
        launches: Int = 0
    ): GameEntity = GameEntity(
        id = id,
        consoleSlug = consoleSlug,
        title = title,
        cleanSearchTitle = title.lowercase(),
        filePath = "/storage/emulated/0/ROMs/$consoleSlug/$title.rom",
        fileName = "$title.rom",
        fileSizeBytes = size,
        lastPlayedAt = lastPlayed,
        launchCount = launches,
        totalPlayTimeMs = playMs
    )
}
