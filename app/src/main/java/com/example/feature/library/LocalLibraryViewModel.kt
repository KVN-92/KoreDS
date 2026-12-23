package com.example.feature.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.di.AppContainer
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.launcher.EmulatorAssignment
import com.example.data.launcher.EmulatorConfigJsonCodec
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.LaunchOutcome
import com.example.data.launcher.ObtainiumPackSnapshot
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionGameCrossRef
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.data.local.UserSettings
import com.example.data.remote.RommRomItem
import com.example.data.remote.ScrapeProgress
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.model.ConsoleSystem
import com.example.model.EmulatorPreset
import com.example.model.SecondScreenLaunchPolicy
import com.example.system.ActiveGameSession
import com.example.util.TitleNormalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class GameSortOrder(val shortLabel: String) {
    TITLE("A–Z"),
    RECENTLY_PLAYED("Recent"),
    MOST_PLAYED("Most Played"),
    FAVORITES_FIRST("Favorites");

    fun next(): GameSortOrder = entries[(ordinal + 1) % entries.size]
}

@Immutable
sealed class LibraryShelf {
    data object AllConsoles : LibraryShelf()
    data object Favorites : LibraryShelf()
    data object ContinuePlaying : LibraryShelf()
    data class CustomCollection(val collectionId: String) : LibraryShelf()
}

@Immutable
data class ConsoleScrollMemory(
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0,
    val focusedItemId: String? = null
)

@Immutable
sealed class PendingLibraryChangePrompt {
    data class NewRomsDetected(val fingerprint: String) : PendingLibraryChangePrompt()
    data class NewUpdateApkDetected(val apkFilePath: String, val apkFileName: String, val fingerprint: String) : PendingLibraryChangePrompt()
}

@Immutable
data class ConsoleFolderItem(
    val system: ConsoleSystem,
    val gameCount: Int,
    val customCoverUri: String?,
    val preferredPresetId: String?,
    val customEmulatorPackage: String?
)

@Immutable
data class MissingEmulatorPrompt(
    val game: GameEntity,
    val recommendedPresets: List<EmulatorPreset>,
    val installedApps: List<InstalledAppInfo>,
    val isMissingAlert: Boolean = true,
    val missingReason: String = ""
)

@Immutable
data class LocalLibraryStats(
    val totalGames: Int = 0,
    val populatedConsoles: Int = 0,
    val totalRomBytes: Long = 0L,
    val totalPlayTimeMs: Long = 0L,
    val recentGames: List<GameEntity> = emptyList(),
    val favoritesCount: Int = 0,
    val hiddenCount: Int = 0
)

@Immutable
data class LocalLibraryUiState(
    val allGames: List<GameEntity> = emptyList(),
    val consoleFolders: List<ConsoleFolderItem> = emptyList(),
    val hiddenEmptyConsoleCount: Int = 0,
    val globalSearchGames: List<GameEntity> = emptyList(),
    val consoleOverrides: Map<String, ConsoleOverrideEntity> = emptyMap(),
    val activeConsoleGames: List<GameEntity> = emptyList(),
    val activeShelf: LibraryShelf = LibraryShelf.AllConsoles,
    val collections: List<CollectionEntity> = emptyList(),
    val collectionGameRefs: List<CollectionGameCrossRef> = emptyList(),
    val selectedConsoleSlug: String? = null,
    val highlightedConsoleSlug: String? = "nds",
    val highlightedGame: GameEntity? = null,
    val libraryStats: LocalLibraryStats = LocalLibraryStats(),
    val searchQuery: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.TITLE,
    val isScanning: Boolean = false,
    val isScanningEmulators: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val emulatorInventory: EmulatorInventorySnapshot = EmulatorInventorySnapshot(),
    val obtainiumPack: ObtainiumPackSnapshot = ObtainiumPackSnapshot.empty(),
    val isRefreshingObtainiumPack: Boolean = false,
    val missingEmulatorPrompt: MissingEmulatorPrompt? = null,
    val scrapeProgress: ScrapeProgress = ScrapeProgress(),
    val pendingChangePrompt: PendingLibraryChangePrompt? = null
)

/**
 * Pure domain helpers for Local Library filtering, sorting, global search, empty-console hiding,
 * Favorites/Custom Collections shelves, and statistics—isolated for fast JVM unit testing.
 */
object LocalLibraryDomain {

    fun computeStats(games: List<GameEntity>): LocalLibraryStats {
        val visible = games.filterNot { it.isHidden }
        val visibleRetro = visible.filterNot { it.isAndroidApp }
        val populated = visibleRetro.map { it.consoleSlug }.distinct().size
        val totalBytes = visibleRetro.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
        val totalPlay = games.sumOf { it.totalPlayTimeMs.coerceAtLeast(0L) }
        val recent = visible
            .filter { it.lastPlayedAt != null }
            .sortedByDescending { it.lastPlayedAt ?: 0L }
            .take(8)
        return LocalLibraryStats(
            totalGames = visible.size,
            populatedConsoles = populated,
            totalRomBytes = totalBytes,
            totalPlayTimeMs = totalPlay,
            recentGames = recent,
            favoritesCount = visible.count { it.isFavorite },
            hiddenCount = games.count { it.isHidden }
        )
    }

    fun buildConsoleFolders(
        games: List<GameEntity>,
        overrides: Map<String, ConsoleOverrideEntity>,
        query: String,
        @Suppress("UNUSED_PARAMETER") hideEmptyConsoles: Boolean = true,
        showHidden: Boolean = false
    ): List<ConsoleFolderItem> {
        val visibleGames = if (showHidden) games else games.filterNot { it.isHidden }
        val counts = visibleGames.groupingBy { it.consoleSlug }.eachCount()
        val populatedItems = ConsoleCatalog.supportedRomSystems.mapNotNull { sys ->
            val count = counts[sys.slug] ?: 0
            if (count <= 0) {
                null
            } else {
                val ov = overrides[sys.slug]
                ConsoleFolderItem(
                    system = sys,
                    gameCount = count,
                    customCoverUri = ov?.customCoverUri,
                    preferredPresetId = ov?.preferredPresetId,
                    customEmulatorPackage = ov?.customEmulatorPackage
                )
            }
        }
        return if (query.isBlank()) {
            populatedItems
        } else {
            populatedItems.filter {
                it.system.displayName.contains(query, ignoreCase = true) ||
                    it.system.slug.contains(query, ignoreCase = true) ||
                    it.system.shortBadge.contains(query, ignoreCase = true) ||
                    ConsoleCatalog.esdeFolderNameFor(it.system.slug).contains(query, ignoreCase = true)
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun countHiddenEmptyConsoles(
        games: List<GameEntity>,
        hideEmptyConsoles: Boolean,
        showHidden: Boolean
    ): Int = 0

    /**
     * Global Home Search: matches game titles, custom titles, filenames, or console badges
     * across ALL consoles whenever the user types/voice-searches from the main Library screen.
     */
    fun filterGlobalSearchGames(
        games: List<GameEntity>,
        query: String,
        showHidden: Boolean = false
    ): List<GameEntity> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return emptyList()
        val pool = if (showHidden) games else games.filterNot { it.isHidden }
        return pool
            .filter { g ->
                g.displayTitle.contains(trimmed, ignoreCase = true) ||
                    g.title.contains(trimmed, ignoreCase = true) ||
                    g.fileName.contains(trimmed, ignoreCase = true) ||
                    g.consoleSlug.contains(trimmed, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<GameEntity> { it.displayTitle.startsWith(trimmed, ignoreCase = true) }
                    .thenBy { it.displayTitle.lowercase() }
            )
            .take(60)
    }

    fun filterAndSortGames(
        games: List<GameEntity>,
        consoleSlug: String?,
        query: String,
        sort: GameSortOrder,
        showHidden: Boolean = false,
        shelf: LibraryShelf = LibraryShelf.AllConsoles,
        collectionGameIds: Set<String> = emptySet()
    ): List<GameEntity> {
        val visibilityPool = if (showHidden) games else games.filterNot { it.isHidden }
        val basePool = when {
            consoleSlug != null -> visibilityPool.filter { it.consoleSlug == consoleSlug }
            shelf is LibraryShelf.Favorites -> visibilityPool.filter { it.isFavorite }
            shelf is LibraryShelf.ContinuePlaying -> visibilityPool.filter { it.lastPlayedAt != null }
            shelf is LibraryShelf.CustomCollection -> visibilityPool.filter { it.id in collectionGameIds }
            else -> return emptyList()
        }
        val filtered = if (query.isBlank()) {
            basePool
        } else {
            basePool.filter {
                it.displayTitle.contains(query, ignoreCase = true) ||
                    it.title.contains(query, ignoreCase = true) ||
                    it.fileName.contains(query, ignoreCase = true)
            }
        }
        return when (sort) {
            GameSortOrder.TITLE -> filtered.sortedBy { it.displayTitle.lowercase() }
            GameSortOrder.RECENTLY_PLAYED -> filtered.sortedWith(
                compareByDescending<GameEntity> { it.lastPlayedAt ?: 0L }
                    .thenBy { it.displayTitle.lowercase() }
            )
            GameSortOrder.MOST_PLAYED -> filtered.sortedWith(
                compareByDescending<GameEntity> { it.launchCount }
                    .thenBy { it.displayTitle.lowercase() }
            )
            GameSortOrder.FAVORITES_FIRST -> filtered.sortedWith(
                compareByDescending<GameEntity> { it.isFavorite }
                    .thenBy { it.displayTitle.lowercase() }
            )
        }
    }
}

/**
 * Owns the Local Library feature: dual-root ES-DE ROM folder scanning, multi-disc folding,
 * curated Android apps, Favorites & Custom Collections, per-game metadata/covers,
 * cancellable parallel Libretro scraping, 15s debounced emulator detection, per-console scroll
 * memory, lightweight startup change detection, and Usage Access playtime logging.
 */
class LocalLibraryViewModel(
    private val container: AppContainer
) : ViewModel() {

    companion object {
        const val EMULATOR_RESCAN_COOLDOWN_MS = 15_000L
    }

    private val dao = container.dao
    private val preferences = container.preferences
    private val scanner = container.scanner
    private val emulatorScanner = container.emulatorScanner
    private val obtainiumPackRepository = container.obtainiumPackRepository
    private val launcher = container.launcher
    private val scraper = container.scraper
    private val permissionsManager = container.permissionsManager
    private val playtimeTracker = container.playtimeTracker
    private val statusBus = container.statusBus

    // Lifecycle-independent scope so AYN Thor lid closure keeps artwork scraping alive
    private val backgroundJobsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeGameSession: ActiveGameSession? = null

    @Volatile
    private var lastEmulatorScanMs: Long = 0L

    @Volatile
    private var pendingExternalInstallReturn: Boolean = false

    @Volatile
    private var activeScrapeJob: Job? = null

    private val scrollMemoryMap = ConcurrentHashMap<String, ConsoleScrollMemory>()

    private val _selectedConsoleSlug = MutableStateFlow<String?>(null)
    val selectedConsoleSlug: StateFlow<String?> = _selectedConsoleSlug.asStateFlow()

    private val _activeShelf = MutableStateFlow<LibraryShelf>(LibraryShelf.AllConsoles)
    val activeShelf: StateFlow<LibraryShelf> = _activeShelf.asStateFlow()

    private val _highlightedConsoleSlug = MutableStateFlow<String?>("nds")
    val highlightedConsoleSlug: StateFlow<String?> = _highlightedConsoleSlug.asStateFlow()

    private val _highlightedGame = MutableStateFlow<GameEntity?>(null)
    val highlightedGame: StateFlow<GameEntity?> = _highlightedGame.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(GameSortOrder.TITLE)
    val sortOrder: StateFlow<GameSortOrder> = _sortOrder.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isScanningEmulators = MutableStateFlow(false)
    val isScanningEmulators: StateFlow<Boolean> = _isScanningEmulators.asStateFlow()

    private val _obtainiumPack = MutableStateFlow(ObtainiumPackSnapshot.empty())
    val obtainiumPack: StateFlow<ObtainiumPackSnapshot> = _obtainiumPack.asStateFlow()

    private val _isRefreshingObtainiumPack = MutableStateFlow(false)
    val isRefreshingObtainiumPack: StateFlow<Boolean> = _isRefreshingObtainiumPack.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _emulatorInventory = MutableStateFlow(EmulatorInventorySnapshot())
    val emulatorInventory: StateFlow<EmulatorInventorySnapshot> = _emulatorInventory.asStateFlow()

    private val _missingEmulatorPrompt = MutableStateFlow<MissingEmulatorPrompt?>(null)
    val missingEmulatorPrompt: StateFlow<MissingEmulatorPrompt?> = _missingEmulatorPrompt.asStateFlow()

    private val _pendingChangePrompt = MutableStateFlow<PendingLibraryChangePrompt?>(null)
    val pendingChangePrompt: StateFlow<PendingLibraryChangePrompt?> = _pendingChangePrompt.asStateFlow()

    val scrapeProgress: StateFlow<ScrapeProgress> = scraper.progress

    val allGames: StateFlow<List<GameEntity>> = dao.observeAllGames().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val collections: StateFlow<List<CollectionEntity>> = dao.observeCollections().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val collectionGameRefs: StateFlow<List<CollectionGameCrossRef>> = dao.observeCollectionGameRefs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val libraryStats: StateFlow<LocalLibraryStats> = allGames
        .map { LocalLibraryDomain.computeStats(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LocalLibraryStats()
        )

    val consoleOverrides: StateFlow<Map<String, ConsoleOverrideEntity>> =
        dao.observeConsoleOverrides()
            .map { list -> list.associateBy { it.consoleSlug } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )

    private val libraryPrefsSlice = preferences.settingsFlow
        .map { it.hideEmptyConsoles to it.showHiddenGames }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = true to false
        )

    val consoleFolders: StateFlow<List<ConsoleFolderItem>> = combine(
        allGames,
        consoleOverrides,
        _searchQuery,
        libraryPrefsSlice
    ) { games, overrides, query, (hideEmpty, showHidden) ->
        LocalLibraryDomain.buildConsoleFolders(
            games = games,
            overrides = overrides,
            query = query,
            hideEmptyConsoles = hideEmpty,
            showHidden = showHidden
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val hiddenEmptyConsoleCount: StateFlow<Int> = combine(
        allGames,
        libraryPrefsSlice
    ) { games, (hideEmpty, showHidden) ->
        LocalLibraryDomain.countHiddenEmptyConsoles(games, hideEmpty, showHidden)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    private val globalSearchGames: StateFlow<List<GameEntity>> = combine(
        allGames,
        _searchQuery,
        _selectedConsoleSlug,
        libraryPrefsSlice
    ) { games, query, selectedSlug, (_, showHidden) ->
        if (selectedSlug != null || query.isBlank()) {
            emptyList()
        } else {
            LocalLibraryDomain.filterGlobalSearchGames(games, query, showHidden)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeConsoleGames: StateFlow<List<GameEntity>> = combine(
        allGames,
        combine(_selectedConsoleSlug, _activeShelf, collectionGameRefs) { slug, shelf, refs ->
            Triple(slug, shelf, refs)
        },
        _searchQuery,
        _sortOrder,
        libraryPrefsSlice
    ) { games, (slug, shelf, refs), query, sort, (_, showHidden) ->
        val collIds = if (shelf is LibraryShelf.CustomCollection) {
            refs.filter { it.collectionId == shelf.collectionId }.mapTo(HashSet()) { it.gameId }
        } else {
            emptySet()
        }
        LocalLibraryDomain.filterAndSortGames(
            games = games,
            consoleSlug = slug,
            query = query,
            sort = sort,
            showHidden = showHidden,
            shelf = shelf,
            collectionGameIds = collIds
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val dataSlice = combine(
        allGames,
        consoleFolders,
        consoleOverrides,
        activeConsoleGames,
        libraryStats
    ) { games, folders, overrides, active, stats ->
        LibraryDataSlice(games, folders, overrides, active, stats)
    }

    private val extraDataSlice = combine(
        hiddenEmptyConsoleCount,
        globalSearchGames,
        _activeShelf,
        collections,
        collectionGameRefs
    ) { hiddenEmpty, globalSearch, shelf, colls, refs ->
        LibraryExtraDataSlice(hiddenEmpty, globalSearch, shelf, colls, refs)
    }

    private val selectionSlice = combine(
        _selectedConsoleSlug,
        _highlightedConsoleSlug,
        _highlightedGame,
        _searchQuery,
        _sortOrder
    ) { sel, hlConsole, hlGame, q, sort ->
        LibrarySelectionSlice(sel, hlConsole, hlGame, q, sort)
    }

    private val toolsSlice = combine(
        _isScanning,
        _installedApps,
        _missingEmulatorPrompt,
        scrapeProgress,
        _pendingChangePrompt
    ) { scanning, apps, prompt, scrape, pendingChange ->
        LibraryToolsSlice(scanning, apps, prompt, scrape, pendingChange)
    }

    val uiState: StateFlow<LocalLibraryUiState> = combine(
        dataSlice,
        extraDataSlice,
        selectionSlice,
        toolsSlice,
        combine(
            _isScanningEmulators,
            _emulatorInventory,
            _obtainiumPack,
            _isRefreshingObtainiumPack
        ) { scanningEmus, inv, pack, refreshingPack ->
            EmulatorAndPackSlice(scanningEmus, inv, pack, refreshingPack)
        }
    ) { data, extra, selection, tools, emuPack ->
        LocalLibraryUiState(
            allGames = data.allGames,
            consoleFolders = data.consoleFolders,
            hiddenEmptyConsoleCount = extra.hiddenEmptyConsoleCount,
            globalSearchGames = extra.globalSearchGames,
            consoleOverrides = data.consoleOverrides,
            activeConsoleGames = data.activeConsoleGames,
            activeShelf = extra.activeShelf,
            collections = extra.collections,
            collectionGameRefs = extra.collectionGameRefs,
            selectedConsoleSlug = selection.selectedConsoleSlug,
            highlightedConsoleSlug = selection.highlightedConsoleSlug,
            highlightedGame = selection.highlightedGame,
            libraryStats = data.libraryStats,
            searchQuery = selection.searchQuery,
            sortOrder = selection.sortOrder,
            isScanning = tools.isScanning,
            isScanningEmulators = emuPack.isScanningEmulators,
            installedApps = tools.installedApps,
            emulatorInventory = emuPack.inventory,
            obtainiumPack = emuPack.obtainiumPack,
            isRefreshingObtainiumPack = emuPack.isRefreshingObtainiumPack,
            missingEmulatorPrompt = tools.missingEmulatorPrompt,
            scrapeProgress = tools.scrapeProgress,
            pendingChangePrompt = tools.pendingChangePrompt
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LocalLibraryUiState()
    )

    init {
        viewModelScope.launch {
            _obtainiumPack.value = obtainiumPackRepository.loadInitialSnapshot()
            rescanEmulators(silent = true, respectCooldown = false)
            val currentSettings = preferences.settingsFlow.first()
            val existingCount = dao.getAllGamesOnce().size
            if (existingCount == 0 && currentSettings.allConfiguredRomsPaths.any { File(it).exists() }) {
                scanLibrary(
                    silent = true,
                    explicitPath = currentSettings.effectiveRomsPath,
                    explicitMediaPath = currentSettings.effectiveMediaPath
                )
            } else {
                checkForPendingLibraryChanges()
            }
            // Quiet background refresh at most once every 24 hours
            refreshObtainiumPack(force = false)
        }
        // Auto-return to Home if all visible games inside an open console are hidden or removed
        viewModelScope.launch {
            combine(
                allGames,
                _selectedConsoleSlug,
                _searchQuery,
                libraryPrefsSlice
            ) { games, selectedSlug, query, (_, showHidden) ->
                if (selectedSlug == null || query.isNotBlank()) {
                    false
                } else {
                    games.none { g -> g.consoleSlug == selectedSlug && (showHidden || !g.isHidden) }
                }
            }.collect { shouldCloseEmptyConsole ->
                if (shouldCloseEmptyConsole && !_isScanning.value) {
                    _selectedConsoleSlug.value = null
                    _highlightedGame.value = null
                }
            }
        }
    }

    fun markExternalEmulatorActionLaunched() {
        pendingExternalInstallReturn = true
    }

    fun shouldImmediateRescanOnResume(): Boolean {
        val immediate = pendingExternalInstallReturn || _missingEmulatorPrompt.value != null
        pendingExternalInstallReturn = false
        return immediate
    }

    fun refreshObtainiumPack(force: Boolean = true) {
        if (_isRefreshingObtainiumPack.value) return
        viewModelScope.launch {
            _isRefreshingObtainiumPack.value = true
            val refreshed = obtainiumPackRepository.refreshIfStale(force = force)
            _obtainiumPack.value = refreshed
            _isRefreshingObtainiumPack.value = false
            if (force) {
                statusBus.postInline(
                    "emulators",
                    "Obtainium Pack ${refreshed.versionTag} ready (${refreshed.emulatorApps.size} emulators) ✓"
                )
            }
        }
    }

    fun confirmRetroArchCoreInstalled(coreFileName: String) {
        viewModelScope.launch {
            preferences.setConfirmedRetroArchCore(coreFileName, confirmed = true)
            rescanEmulators(silent = true, respectCooldown = false)
            statusBus.postInline("emulators", "Confirmed RetroArch core locally ✓")
        }
    }

    fun revokeConfirmedRetroArchCore(coreFileName: String) {
        viewModelScope.launch {
            preferences.setConfirmedRetroArchCore(coreFileName, confirmed = false)
            rescanEmulators(silent = true, respectCooldown = false)
            statusBus.postInline("emulators", "Removed confirmed RetroArch core")
        }
    }

    fun clearAllConfirmedRetroArchCores() {
        viewModelScope.launch {
            preferences.clearAllConfirmedRetroArchCores()
            rescanEmulators(silent = true, respectCooldown = false)
            statusBus.postInline("emulators", "Cleared all manually confirmed cores")
        }
    }

    fun rescanEmulators(silent: Boolean = false, respectCooldown: Boolean = false) {
        if (_isScanningEmulators.value) return
        val now = System.currentTimeMillis()
        if (respectCooldown && lastEmulatorScanMs > 0L && (now - lastEmulatorScanMs) < EMULATOR_RESCAN_COOLDOWN_MS) {
            return
        }
        viewModelScope.launch {
            _isScanningEmulators.value = true
            val confirmedCores = preferences.settingsFlow.first().confirmedRetroArchCores
            val snapshot = emulatorScanner.scanAll(userConfirmedCores = confirmedCores)
            lastEmulatorScanMs = System.currentTimeMillis()
            _emulatorInventory.value = snapshot
            if (snapshot.allInstalledApps.isNotEmpty()) {
                _installedApps.value = snapshot.allInstalledApps
                pruneUninstalledPinnedAndroidApps(snapshot.allInstalledApps)
            } else if (_installedApps.value.isEmpty()) {
                val apps = scanner.queryLaunchableInstalledApps()
                _installedApps.value = apps
                pruneUninstalledPinnedAndroidApps(apps)
            }
            _isScanningEmulators.value = false
            if (!silent) {
                val emuCount = snapshot.installedStandalone.size + snapshot.installedRetroArch.size
                val coreCount = snapshot.detectedCores.size
                val msg = "$emuCount emulator(s) & $coreCount RetroArch core(s) detected ✓"
                statusBus.postInline("emulators", msg)
            }
        }
    }

    /**
     * Lightweight startup/resume fingerprint check that detects newly dropped ROMs or update APKs
     * and surfaces a one-time prompt instead of running heavy background rescans on every resume.
     */
    fun checkForPendingLibraryChanges() {
        if (_isScanning.value) return
        viewModelScope.launch {
            val current = preferences.settingsFlow.first()
            val romRoots = current.allConfiguredRomsPaths
            val romFingerprint = scanner.computeRomsFingerprint(romRoots)
            if (romFingerprint.isNotBlank() &&
                current.lastRomFingerprint.isNotBlank() &&
                romFingerprint != current.lastRomFingerprint
            ) {
                _pendingChangePrompt.value = PendingLibraryChangePrompt.NewRomsDetected(romFingerprint)
                return@launch
            } else if (romFingerprint.isNotBlank() && current.lastRomFingerprint.isBlank()) {
                preferences.setLastRomFingerprint(romFingerprint)
            }
        }
    }

    fun dismissPendingLibraryChangePrompt() {
        val currentPrompt = _pendingChangePrompt.value ?: return
        _pendingChangePrompt.value = null
        viewModelScope.launch {
            when (currentPrompt) {
                is PendingLibraryChangePrompt.NewRomsDetected ->
                    preferences.setLastRomFingerprint(currentPrompt.fingerprint)
                is PendingLibraryChangePrompt.NewUpdateApkDetected ->
                    preferences.setLastUpdatesFingerprint(currentPrompt.fingerprint)
            }
        }
    }

    fun ensureInstalledAppsLoaded() {
        viewModelScope.launch {
            val apps = scanner.queryLaunchableInstalledApps()
            if (apps.isNotEmpty() || _installedApps.value.isEmpty()) {
                _installedApps.value = apps
            }
            pruneUninstalledPinnedAndroidApps(apps)
        }
    }

    fun pruneUninstalledPinnedAndroidApps() {
        ensureInstalledAppsLoaded()
    }

    private suspend fun pruneUninstalledPinnedAndroidApps(installed: List<InstalledAppInfo>) {
        if (installed.isEmpty()) return
        val installedPackages = installed.mapTo(HashSet()) { it.packageName }
        val staleIds = dao.getAllAndroidGamesOnce()
            .filter { it.filePath !in installedPackages }
            .map { it.id }
        if (staleIds.isNotEmpty()) {
            dao.deleteGamesByIdsSafely(staleIds)
            if (_highlightedGame.value?.id in staleIds) {
                _highlightedGame.value = null
            }
        }
    }

    fun hasActiveExternalGameSession(): Boolean = activeGameSession != null

    fun recordForegroundPlaytimeOnResume() {
        val session = activeGameSession ?: return
        activeGameSession = null
        viewModelScope.launch(Dispatchers.IO) {
            if (permissionsManager.hasUsageStatsPermission()) {
                val now = System.currentTimeMillis()
                val deltaMs = playtimeTracker.measureForegroundDurationMs(
                    targetPackage = session.targetPackage,
                    startMs = session.startedAtMs,
                    endMs = now
                )
                if (deltaMs >= 10_000L) {
                    dao.addPlayTime(session.gameId, deltaMs)
                    val refreshed = dao.getGameById(session.gameId)
                    if (refreshed != null && _highlightedGame.value?.id == session.gameId) {
                        _highlightedGame.value = refreshed
                    }
                }
            }
        }
    }

    fun saveScrollMemory(key: String, firstVisibleIndex: Int, firstVisibleOffset: Int, focusedItemId: String?) {
        scrollMemoryMap[key] = ConsoleScrollMemory(
            firstVisibleItemIndex = firstVisibleIndex.coerceAtLeast(0),
            firstVisibleItemScrollOffset = firstVisibleOffset.coerceAtLeast(0),
            focusedItemId = focusedItemId
        )
    }

    fun getScrollMemory(key: String): ConsoleScrollMemory? = scrollMemoryMap[key]

    fun openConsoleFolder(slug: String, onGameHighlightedCallback: (GameEntity?) -> Unit = {}) {
        _activeShelf.value = LibraryShelf.AllConsoles
        _selectedConsoleSlug.value = slug
        _highlightedConsoleSlug.value = slug
        _searchQuery.value = ""
        val rememberedId = scrollMemoryMap["console::$slug"]?.focusedItemId
        val consoleGames = allGames.value.filter { it.consoleSlug == slug && !it.isHidden }
        val targetGame = rememberedId?.let { id -> consoleGames.firstOrNull { it.id == id } }
            ?: consoleGames.firstOrNull()
        setHighlightedGame(targetGame, onGameHighlightedCallback)
    }

    fun selectShelf(shelf: LibraryShelf, onGameHighlightedCallback: (GameEntity?) -> Unit = {}) {
        _selectedConsoleSlug.value = null
        _activeShelf.value = shelf
        _searchQuery.value = ""
        when (shelf) {
            LibraryShelf.AllConsoles -> setHighlightedGame(null, onGameHighlightedCallback)
            LibraryShelf.Favorites -> {
                val firstFav = allGames.value.firstOrNull { it.isFavorite && !it.isHidden }
                setHighlightedGame(firstFav, onGameHighlightedCallback)
            }
            LibraryShelf.ContinuePlaying -> {
                _sortOrder.value = GameSortOrder.RECENTLY_PLAYED
                val firstRecent = allGames.value
                    .filter { !it.isHidden && it.lastPlayedAt != null }
                    .maxByOrNull { it.lastPlayedAt ?: 0L }
                setHighlightedGame(firstRecent, onGameHighlightedCallback)
            }
            is LibraryShelf.CustomCollection -> {
                val ids = collectionGameRefs.value
                    .filter { it.collectionId == shelf.collectionId }
                    .mapTo(HashSet()) { it.gameId }
                val firstInColl = allGames.value.firstOrNull { it.id in ids && !it.isHidden }
                setHighlightedGame(firstInColl, onGameHighlightedCallback)
            }
        }
    }

    fun closeConsoleFolder(onClearedHighlight: () -> Unit = {}) {
        _selectedConsoleSlug.value = null
        _activeShelf.value = LibraryShelf.AllConsoles
        _highlightedGame.value = null
        _searchQuery.value = ""
        onClearedHighlight()
    }

    fun onConsoleHighlighted(slug: String) {
        _highlightedConsoleSlug.value = slug
    }

    fun setHighlightedGame(game: GameEntity?, onGameHighlightedCallback: (GameEntity?) -> Unit = {}) {
        _highlightedGame.value = game
        onGameHighlightedCallback(game)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: GameSortOrder) {
        _sortOrder.value = order
    }

    fun toggleGameFavorite(game: GameEntity): Boolean {
        val nextFav = !game.isFavorite
        viewModelScope.launch {
            dao.setGameFavorite(game.id, nextFav)
            if (_highlightedGame.value?.id == game.id) {
                _highlightedGame.value = game.copy(isFavorite = nextFav)
            }
            statusBus.post(
                if (nextFav) "Added ${game.displayTitle} to Favorites"
                else "Removed ${game.displayTitle} from Favorites"
            )
        }
        return nextFav
    }

    fun setGameHidden(game: GameEntity, hidden: Boolean) {
        viewModelScope.launch {
            dao.setGameHidden(game.id, hidden)
            if (_highlightedGame.value?.id == game.id) {
                _highlightedGame.value = if (hidden) null else game.copy(isHidden = false)
            }
        }
    }

    fun batchSetFavorite(gameIds: Set<String>, favorite: Boolean) {
        if (gameIds.isEmpty()) return
        viewModelScope.launch {
            gameIds.forEach { id -> dao.setGameFavorite(id, favorite) }
            statusBus.post(
                if (favorite) "Favorited ${gameIds.size} games"
                else "Unfavorited ${gameIds.size} games"
            )
        }
    }

    fun batchSetHidden(gameIds: Set<String>, hidden: Boolean) {
        if (gameIds.isEmpty()) return
        viewModelScope.launch {
            gameIds.forEach { id -> dao.setGameHidden(id, hidden) }
            if (hidden && _highlightedGame.value?.id in gameIds) {
                _highlightedGame.value = null
            }
            statusBus.post(
                if (hidden) "Hidden ${gameIds.size} games"
                else "Restored ${gameIds.size} games"
            )
        }
    }

    fun batchAddToCollection(gameIds: Set<String>, collectionId: String) {
        if (gameIds.isEmpty()) return
        viewModelScope.launch {
            gameIds.forEach { id ->
                dao.upsertCollectionGameRef(
                    CollectionGameCrossRef(collectionId = collectionId, gameId = id)
                )
            }
            val collName = collections.value.firstOrNull { it.id == collectionId }?.name ?: "Collection"
            statusBus.post("Added ${gameIds.size} games to $collName")
        }
    }

    fun removeFromContinuePlaying(game: GameEntity) {
        viewModelScope.launch {
            dao.clearLastPlayed(game.id)
            if (_highlightedGame.value?.id == game.id) {
                _highlightedGame.value = game.copy(lastPlayedAt = null)
            }
        }
    }

    fun saveGameMetadata(
        game: GameEntity,
        customTitle: String?,
        customCoverSourceUri: String?,
        clearCustomCover: Boolean,
        isFavorite: Boolean,
        isHidden: Boolean,
        secondScreenPolicy: SecondScreenLaunchPolicy,
        selectedCollectionIds: Set<String>
    ) {
        viewModelScope.launch {
            val currentSettings = preferences.settingsFlow.first()
            val normalizedCustomTitle = customTitle?.trim()?.takeIf { it.isNotBlank() && it != game.title }
            val nextSecondScreen = if (secondScreenPolicy == SecondScreenLaunchPolicy.AUTO) {
                null
            } else {
                secondScreenPolicy.storageKey
            }
            val nextBoxartUrl = when {
                clearCustomCover -> null
                !customCoverSourceUri.isNullOrBlank() -> {
                    KoreWorkspaceManager.persistGameCustomCover(
                        context = container.appContext,
                        sourceUriString = customCoverSourceUri,
                        mediaRootPath = currentSettings.effectiveMediaPath,
                        consoleSlug = game.consoleSlug,
                        romFileName = game.fileName
                    ) ?: game.boxartUrl
                }
                else -> game.boxartUrl
            }

            dao.updateGameMetadata(
                gameId = game.id,
                customTitle = normalizedCustomTitle,
                isFavorite = isFavorite,
                isHidden = isHidden,
                secondScreenMode = nextSecondScreen,
                boxartUrl = nextBoxartUrl
            )
            dao.clearCollectionsForGame(game.id)
            selectedCollectionIds.forEach { collId ->
                dao.upsertCollectionGameRef(CollectionGameCrossRef(collectionId = collId, gameId = game.id))
            }

            val updated = dao.getGameById(game.id)
            if (_highlightedGame.value?.id == game.id && updated != null) {
                _highlightedGame.value = updated
            }
            statusBus.post("Saved metadata for ${updated?.displayTitle ?: game.displayTitle}")
        }
    }

    fun createCollection(name: String, accentColorHex: Long = 0xFF00E5FF) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val entity = CollectionEntity(
                id = "coll_${UUID.randomUUID().toString().take(8)}",
                name = clean,
                accentColorHex = accentColorHex,
                createdAt = System.currentTimeMillis()
            )
            dao.upsertCollection(entity)
            statusBus.post("Created collection \"$clean\"")
        }
    }

    fun renameCollection(collectionId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            dao.renameCollection(collectionId, clean)
            statusBus.post("Renamed collection to \"$clean\"")
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            val existing = collections.value.firstOrNull { it.id == collectionId }
            dao.deleteCollectionAndLinks(collectionId)
            val shelf = _activeShelf.value
            if (shelf is LibraryShelf.CustomCollection && shelf.collectionId == collectionId) {
                _activeShelf.value = LibraryShelf.AllConsoles
            }
            statusBus.post("Deleted collection \"${existing?.name ?: collectionId}\"")
        }
    }

    fun toggleGameInCollection(gameId: String, collectionId: String, included: Boolean) {
        viewModelScope.launch {
            if (included) {
                dao.upsertCollectionGameRef(CollectionGameCrossRef(collectionId = collectionId, gameId = gameId))
            } else {
                dao.removeGameFromCollection(collectionId = collectionId, gameId = gameId)
            }
        }
    }

    /** Picks a random visible game from the current console/shelf (or entire library if at root). */
    fun pickRandomGame(excludeGameId: String? = null): GameEntity? {
        val pool = if (_selectedConsoleSlug.value != null || _activeShelf.value != LibraryShelf.AllConsoles) {
            activeConsoleGames.value
        } else {
            allGames.value.filterNot { it.isHidden }
        }
        if (pool.isEmpty()) return null
        val filtered = if (pool.size > 1 && excludeGameId != null) {
            pool.filterNot { it.id == excludeGameId }
        } else {
            pool
        }
        return filtered.randomOrNull()
    }

    fun saveWorkspaceAndScan(
        workspaceRootPath: String,
        useCustomRomsPath: Boolean,
        customRomsPath: String,
        useCustomMediaPath: Boolean,
        customMediaPath: String,
        useSecondaryRomsPath: Boolean? = null,
        secondaryRomsPath: String? = null,
        onWorkspaceChanged: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val current = preferences.settingsFlow.first()
            preferences.saveWorkspaceSettings(
                workspaceRootPath = workspaceRootPath,
                useCustomRomsPath = useCustomRomsPath,
                customRomsPath = customRomsPath,
                useCustomMediaPath = useCustomMediaPath,
                customMediaPath = customMediaPath,
                useSecondaryRomsPath = useSecondaryRomsPath ?: current.useSecondaryRomsPath,
                secondaryRomsPath = secondaryRomsPath ?: current.secondaryRomsPath
            )
            val updated = preferences.settingsFlow.first()
            onWorkspaceChanged()
            scanLibrary(
                silent = false,
                explicitPath = updated.effectiveRomsPath,
                explicitMediaPath = updated.effectiveMediaPath
            )
        }
    }

    fun createFullWorkspace(
        workspaceRootPath: String? = null,
        useCustomRomsPath: Boolean? = null,
        customRomsPath: String? = null,
        useCustomMediaPath: Boolean? = null,
        customMediaPath: String? = null,
        onWorkspaceChanged: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val current = preferences.settingsFlow.first()
            val targetRoot = workspaceRootPath?.trim()?.takeIf { it.isNotBlank() } ?: current.workspaceRootPath
            val targetUseCustomRoms = useCustomRomsPath ?: current.useCustomRomsPath
            val targetCustomRoms = customRomsPath?.trim()?.takeIf { it.isNotBlank() } ?: current.rootRomsPath
            val targetUseCustomMedia = useCustomMediaPath ?: current.useCustomMediaPath
            val targetCustomMedia = customMediaPath?.trim()?.takeIf { it.isNotBlank() } ?: current.customMediaPath

            preferences.saveWorkspaceSettings(
                workspaceRootPath = targetRoot,
                useCustomRomsPath = targetUseCustomRoms,
                customRomsPath = targetCustomRoms,
                useCustomMediaPath = targetUseCustomMedia,
                customMediaPath = targetCustomMedia,
                useSecondaryRomsPath = current.useSecondaryRomsPath,
                secondaryRomsPath = current.secondaryRomsPath
            )
            val saved = preferences.settingsFlow.first()
            KoreWorkspaceManager.createFullWorkspace(
                workspaceRootPath = saved.workspaceRootPath,
                effectiveRomsPath = saved.effectiveRomsPath,
                effectiveMediaPath = saved.effectiveMediaPath
            ).onSuccess { report ->
                onWorkspaceChanged()
                val summary = if (report.foldersCreated > 0) {
                    "KoreDS Root ready (${report.foldersCreated} ES-DE folders created) ✓"
                } else {
                    "KoreDS Root verified (all ES-DE folders ready) ✓"
                }
                statusBus.postInline("storage", summary)
                scanLibrary(
                    silent = true,
                    explicitPath = saved.effectiveRomsPath,
                    explicitMediaPath = saved.effectiveMediaPath
                )
            }.onFailure { err ->
                statusBus.postInline(
                    "storage",
                    "Could not create KoreDS root: ${err.localizedMessage}. Grant storage access first.",
                    isError = true
                )
            }
        }
    }

    fun createEsdeRomFolders(
        explicitRomsPath: String? = null,
        onWorkspaceChanged: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val current = preferences.settingsFlow.first()
            val targetRoms = explicitRomsPath?.trim()?.takeIf { it.isNotBlank() } ?: current.effectiveRomsPath
            KoreWorkspaceManager.createEsdeRomFolders(targetRoms)
                .onSuccess { created ->
                    onWorkspaceChanged()
                    statusBus.postInline(
                        "storage",
                        if (created > 0) "Created $created ES-DE ROM folders ✓" else "All ES-DE ROM folders ready ✓"
                    )
                    scanLibrary(
                        silent = true,
                        explicitPath = targetRoms,
                        explicitMediaPath = current.effectiveMediaPath
                    )
                }
                .onFailure { err ->
                    statusBus.postInline(
                        "storage",
                        "Could not create ROM folders: ${err.localizedMessage}. Grant storage access first.",
                        isError = true
                    )
                }
        }
    }

    fun createEsdeMediaFolders(
        explicitMediaPath: String? = null,
        onWorkspaceChanged: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val current = preferences.settingsFlow.first()
            val targetMedia = explicitMediaPath?.trim()?.takeIf { it.isNotBlank() } ?: current.effectiveMediaPath
            KoreWorkspaceManager.createEsdeMediaFolders(targetMedia)
                .onSuccess { created ->
                    onWorkspaceChanged()
                    statusBus.postInline(
                        "storage",
                        if (created > 0) "Created $created ES-DE media folders ✓" else "All ES-DE media folders ready ✓"
                    )
                }
                .onFailure { err ->
                    statusBus.postInline(
                        "storage",
                        "Could not create media folders: ${err.localizedMessage}. Grant storage access first.",
                        isError = true
                    )
                }
        }
    }

    fun scanLibrary(
        silent: Boolean = false,
        explicitPath: String? = null,
        explicitMediaPath: String? = null
    ) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _pendingChangePrompt.value = null
            val current = preferences.settingsFlow.first()
            val primaryPath = explicitPath ?: current.effectiveRomsPath
            val romRoots = buildList {
                add(primaryPath)
                if (current.useSecondaryRomsPath &&
                    current.secondaryRomsPath.isNotBlank() &&
                    !current.secondaryRomsPath.equals(primaryPath, ignoreCase = true)
                ) {
                    add(current.secondaryRomsPath)
                }
            }
            val mediaPath = explicitMediaPath ?: current.effectiveMediaPath
            val report = scanner.scanRootDirectories(romRoots, mediaRootPath = mediaPath)
            val pluginGames = container.gameSourceRegistry.discoverAll(primaryPath)
            if (pluginGames.isNotEmpty()) {
                dao.upsertGames(pluginGames)
            }
            val newFingerprint = scanner.computeRomsFingerprint(romRoots)
            if (newFingerprint.isNotBlank()) {
                preferences.setLastRomFingerprint(newFingerprint)
            }
            val apps = scanner.queryLaunchableInstalledApps()
            _installedApps.value = apps
            pruneUninstalledPinnedAndroidApps(apps)
            _isScanning.value = false
            if (!silent) {
                if (!report.rootExists) {
                    statusBus.postInline(
                        "storage",
                        "Directory not found yet — tap 'Create All Folders' to initialize.",
                        isError = true
                    )
                } else {
                    statusBus.postInline(
                        "storage",
                        "Indexed ${report.totalGamesIndexed + pluginGames.size} games across ${report.consolesMatched} console(s) ✓"
                    )
                }
            }
        }
    }

    fun toggleInstalledAndroidGame(app: InstalledAppInfo, include: Boolean) {
        viewModelScope.launch {
            scanner.setAndroidGameIncluded(app, include)
        }
    }

    fun setCustomConsoleCover(slug: String, coverUri: String?) {
        viewModelScope.launch {
            val currentSettings = preferences.settingsFlow.first()
            val persistedPath = KoreWorkspaceManager.persistConsoleCover(
                context = container.appContext,
                sourceUriString = coverUri,
                workspaceRootPath = currentSettings.workspaceRootPath,
                consoleSlug = slug
            )
            val existing = dao.getConsoleOverride(slug)
            dao.upsertConsoleOverride(
                (existing ?: ConsoleOverrideEntity(consoleSlug = slug)).copy(customCoverUri = persistedPath)
            )
            statusBus.post(
                if (persistedPath != null) {
                    "Saved custom cover for ${slug.uppercase()}"
                } else {
                    "Cleared custom cover for ${slug.uppercase()}"
                }
            )
        }
    }

    fun assignConsoleEmulator(slug: String, assignment: EmulatorAssignment) {
        viewModelScope.launch {
            if (assignment.isAuto) {
                resetConsoleEmulatorToAuto(slug)
                return@launch
            }
            val existing = dao.getConsoleOverride(slug)
            dao.upsertConsoleOverride(
                (existing ?: ConsoleOverrideEntity(consoleSlug = slug)).copy(
                    preferredPresetId = assignment.presetId,
                    customEmulatorPackage = assignment.customPackage,
                    preferredRetroArchCore = assignment.retroArchCoreName,
                    preferredRetroArchPackage = assignment.retroArchPackage
                )
            )
            val consoleName = ConsoleCatalog.getBySlug(slug)?.shortBadge ?: slug.uppercase()
            statusBus.post("Locked manual emulator override for $consoleName")
        }
    }

    fun resetConsoleEmulatorToAuto(slug: String) {
        viewModelScope.launch {
            val existing = dao.getConsoleOverride(slug)
            if (existing != null) {
                dao.upsertConsoleOverride(
                    existing.copy(
                        preferredPresetId = null,
                        customEmulatorPackage = null,
                        preferredRetroArchCore = null,
                        preferredRetroArchPackage = null
                    )
                )
            }
            val consoleName = ConsoleCatalog.getBySlug(slug)?.shortBadge ?: slug.uppercase()
            statusBus.post("Reset $consoleName to Smart Auto-Match")
        }
    }

    fun setConsoleSecondScreenPolicy(slug: String, policy: SecondScreenLaunchPolicy) {
        viewModelScope.launch {
            val existing = dao.getConsoleOverride(slug)
            dao.upsertConsoleOverride(
                (existing ?: ConsoleOverrideEntity(consoleSlug = slug)).copy(
                    secondScreenMode = policy.storageKey
                )
            )
            val consoleName = ConsoleCatalog.getBySlug(slug)?.shortBadge ?: slug.uppercase()
            statusBus.post("$consoleName 2nd-screen policy: ${policy.label}")
        }
    }

    fun cycleConsoleSecondScreenPolicy(slug: String) {
        val current = SecondScreenLaunchPolicy.fromStorageKey(consoleOverrides.value[slug]?.secondScreenMode)
        val entries = SecondScreenLaunchPolicy.entries
        val next = entries[(entries.indexOf(current) + 1) % entries.size]
        setConsoleSecondScreenPolicy(slug, next)
    }

    fun dismissMissingEmulatorPrompt() {
        _missingEmulatorPrompt.value = null
    }

    fun assignGameEmulator(
        game: GameEntity,
        assignment: EmulatorAssignment,
        launchImmediately: Boolean,
        currentSettings: UserSettings,
        onQuickStatusChanged: () -> Unit,
        onPrepareSecondaryDisplay: (
            consoleSlug: String,
            allowPersistentOverlay: Boolean,
            forceReleaseSecondScreen: Boolean?
        ) -> Unit,
        isDualScreenActive: Boolean = false
    ) {
        viewModelScope.launch {
            val isManual = !assignment.isAuto
            dao.updateGameEmulatorAssignment(
                gameId = game.id,
                packageName = assignment.customPackage,
                presetId = assignment.presetId,
                coreName = assignment.retroArchCoreName,
                retroArchPackage = assignment.retroArchPackage
            )
            val updatedGame = game.copy(
                emulatorOverridePackage = assignment.customPackage,
                emulatorOverridePresetId = assignment.presetId,
                emulatorOverrideCoreName = assignment.retroArchCoreName,
                emulatorOverrideRetroArchPackage = assignment.retroArchPackage
            )
            if (_highlightedGame.value?.id == game.id) {
                _highlightedGame.value = updatedGame
            }
            _missingEmulatorPrompt.value = null
            if (launchImmediately) {
                launchGame(
                    game = updatedGame,
                    currentSettings = currentSettings,
                    onQuickStatusChanged = onQuickStatusChanged,
                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                    isDualScreenActive = isDualScreenActive
                )
            } else {
                statusBus.post(
                    if (isManual) "Saved custom emulator for ${game.displayTitle}"
                    else "Reset ${game.displayTitle} to console default"
                )
            }
        }
    }

    fun resetGameEmulatorToAuto(game: GameEntity) {
        viewModelScope.launch {
            dao.updateGameEmulatorAssignment(
                gameId = game.id,
                packageName = null,
                presetId = null,
                coreName = null,
                retroArchPackage = null
            )
            if (_highlightedGame.value?.id == game.id) {
                _highlightedGame.value = game.copy(
                    emulatorOverridePackage = null,
                    emulatorOverridePresetId = null,
                    emulatorOverrideCoreName = null,
                    emulatorOverrideRetroArchPackage = null
                )
            }
            statusBus.post("Reset ${game.displayTitle} to console default")
        }
    }

    fun resetAllEmulatorOverrides() {
        viewModelScope.launch {
            dao.resetAllConsoleEmulatorOverrides()
            dao.clearAllGameEmulatorOverrides()
            _highlightedGame.value?.let { hl ->
                _highlightedGame.value = hl.copy(
                    emulatorOverridePackage = null,
                    emulatorOverridePresetId = null,
                    emulatorOverrideCoreName = null,
                    emulatorOverrideRetroArchPackage = null
                )
            }
            statusBus.post("All console & per-game emulator overrides reset to Smart Auto-Match")
        }
    }

    fun exportEmulatorConfigJson() {
        viewModelScope.launch {
            val currentSettings = preferences.settingsFlow.first()
            val consoleRules = dao.getAllConsoleOverridesOnce()
            val games = allGames.value
            EmulatorConfigJsonCodec.exportToWorkspace(
                workspaceRootPath = currentSettings.workspaceRootPath,
                consoleOverrides = consoleRules,
                gamesWithOverrides = games
            ).onSuccess { file ->
                val customConsoles = consoleRules.count {
                    it.hasManualEmulatorOverride || !it.secondScreenMode.isNullOrBlank()
                }
                val customGames = games.count { !it.isAndroidApp && it.hasManualEmulatorOverride }
                statusBus.postInline(
                    "backup",
                    "Exported $customConsoles console & $customGames game rule(s) to ${file.name} ✓"
                )
            }.onFailure { err ->
                statusBus.postInline("backup", "Could not export emulators.json: ${err.localizedMessage}", isError = true)
            }
        }
    }

    fun importEmulatorConfigJson() {
        viewModelScope.launch {
            val currentSettings = preferences.settingsFlow.first()
            EmulatorConfigJsonCodec.importFromWorkspace(currentSettings.workspaceRootPath)
                .onSuccess { parsed ->
                    var appliedConsoles = 0
                    parsed.consoleRules.forEach { rule ->
                        val existing = dao.getConsoleOverride(rule.consoleSlug)
                        dao.upsertConsoleOverride(
                            (existing ?: ConsoleOverrideEntity(consoleSlug = rule.consoleSlug)).copy(
                                preferredPresetId = rule.preferredPresetId,
                                customEmulatorPackage = rule.customEmulatorPackage,
                                preferredRetroArchCore = rule.preferredRetroArchCore,
                                preferredRetroArchPackage = rule.preferredRetroArchPackage,
                                secondScreenMode = rule.secondScreenMode
                            )
                        )
                        appliedConsoles++
                    }

                    var appliedGames = 0
                    val gamesByKey = allGames.value
                        .filter { !it.isAndroidApp }
                        .associateBy { "${it.consoleSlug}::${it.fileName.lowercase()}" }
                    parsed.gameRules.forEach { rule ->
                        val matched = gamesByKey["${rule.consoleSlug}::${rule.fileName.lowercase()}"]
                            ?: return@forEach
                        dao.updateGameEmulatorAssignment(
                            gameId = matched.id,
                            packageName = rule.emulatorOverridePackage,
                            presetId = rule.emulatorOverridePresetId,
                            coreName = rule.emulatorOverrideCoreName,
                            retroArchPackage = rule.emulatorOverrideRetroArchPackage
                        )
                        appliedGames++
                    }
                    statusBus.postInline(
                        "backup",
                        "Imported $appliedConsoles console & $appliedGames game rule(s) ✓"
                    )
                }
                .onFailure { err ->
                    statusBus.postInline("backup", "Could not import emulators.json: ${err.localizedMessage}", isError = true)
                }
        }
    }

    fun launchGame(
        game: GameEntity,
        currentSettings: UserSettings,
        onQuickStatusChanged: () -> Unit,
        onPrepareSecondaryDisplay: (
            consoleSlug: String,
            allowPersistentOverlay: Boolean,
            forceReleaseSecondScreen: Boolean?
        ) -> Unit,
        isDualScreenActive: Boolean = false
    ) {
        viewModelScope.launch {
            val consoleOv = consoleOverrides.value[game.consoleSlug]
            val inventory = if (_emulatorInventory.value.scannedAtMs == 0L) {
                emulatorScanner.scanAll(userConfirmedCores = currentSettings.confirmedRetroArchCores).also { snap ->
                    _emulatorInventory.value = snap
                    if (snap.allInstalledApps.isNotEmpty()) {
                        _installedApps.value = snap.allInstalledApps
                    }
                }
            } else {
                _emulatorInventory.value
            }
            val outcome = launcher.launchGame(
                game = game,
                consoleOverride = consoleOv,
                inventory = inventory,
                isDualScreenActive = isDualScreenActive,
                onBeforeStartExternalApp = { _, releasesSecondScreen ->
                    if (currentSettings.autoGamingDnd && permissionsManager.hasDndPolicyAccess()) {
                        permissionsManager.engageGamingDnd()
                        onQuickStatusChanged()
                    }
                    onPrepareSecondaryDisplay(
                        game.consoleSlug,
                        currentSettings.persistentSecondaryOverlay,
                        releasesSecondScreen
                    )
                }
            )
            when (outcome) {
                is LaunchOutcome.Launched -> {
                    val now = System.currentTimeMillis()
                    dao.recordGameLaunch(game.id, now)
                    activeGameSession = ActiveGameSession(
                        gameId = game.id,
                        consoleSlug = game.consoleSlug,
                        targetPackage = outcome.targetPackage,
                        startedAtMs = now
                    )
                    _highlightedGame.value = game.copy(
                        lastPlayedAt = now,
                        launchCount = game.launchCount + 1
                    )
                    if (outcome.usedFallback && !outcome.notice.isNullOrBlank()) {
                        statusBus.post(outcome.notice)
                    }
                }
                is LaunchOutcome.MissingEmulator -> {
                    val resolvedPolicy = com.example.data.launcher.SmartEmulatorResolver.resolveForGame(
                        game = game,
                        consoleOverride = consoleOv,
                        inventory = inventory,
                        isDualScreenActive = isDualScreenActive
                    )
                    onPrepareSecondaryDisplay(
                        game.consoleSlug,
                        currentSettings.persistentSecondaryOverlay,
                        resolvedPolicy.releasesSecondScreen
                    )
                    _missingEmulatorPrompt.value = MissingEmulatorPrompt(
                        game = outcome.game,
                        recommendedPresets = outcome.recommendedPresets,
                        installedApps = outcome.installedApps,
                        isMissingAlert = true,
                        missingReason = outcome.missingReason
                    )
                }
                is LaunchOutcome.Error -> {
                    statusBus.post(outcome.message)
                }
            }
        }
    }

    fun scrapeSingleGame(game: GameEntity) {
        backgroundJobsScope.launch {
            val mediaRoot = preferences.settingsFlow.first().effectiveMediaPath
            statusBus.post("Scraping cover art for ${game.displayTitle}…")
            val hit = scraper.scrapeSingleGame(game, mediaRootPath = mediaRoot, overwriteLocal = true)
            val refreshed = dao.getGameById(game.id)
            if (_highlightedGame.value?.id == game.id && refreshed != null) {
                _highlightedGame.value = refreshed
            }
            val lastErr = scraper.progress.value.lastError
            statusBus.post(
                when {
                    hit -> "Saved ES-DE artwork for ${game.displayTitle}"
                    !lastErr.isNullOrBlank() -> "Artwork scrape failed for ${game.displayTitle}: $lastErr"
                    else -> "No matching cover art found for ${game.displayTitle}"
                }
            )
        }
    }

    fun scrapeAllGames(onlyMissing: Boolean, consoleSlugFilter: String? = null) {
        if (activeScrapeJob?.isActive == true) return
        activeScrapeJob = backgroundJobsScope.launch {
            val mediaRoot = preferences.settingsFlow.first().effectiveMediaPath
            val pool = if (consoleSlugFilter != null) {
                allGames.value.filter { it.consoleSlug == consoleSlugFilter && !it.isHidden && !it.isAndroidApp }
            } else {
                allGames.value.filter { !it.isHidden && !it.isAndroidApp }
            }
            scraper.scrapeGames(pool, onlyMissing = onlyMissing, mediaRootPath = mediaRoot)
            val finalState = scraper.progress.value
            statusBus.postInline(
                "scraper",
                when {
                    finalState.wasCancelled -> "Artwork scrape cancelled (${finalState.hits} cover(s) saved)"
                    finalState.hits == 0 && !finalState.lastError.isNullOrBlank() ->
                        "Scrape finished (0 matches — ${finalState.lastError})"
                    else -> "Scrape finished (${finalState.hits} cover(s) saved) ✓"
                }
            )
        }
    }

    fun cancelActiveScrape() {
        activeScrapeJob?.cancel()
        activeScrapeJob = null
        statusBus.postInline("scraper", "Cancelled artwork scrape")
    }

    /**
     * Cross-feature handoff invoked when a RomM cloud download finishes writing a ROM to disk.
     */
    suspend fun indexDownloadedRom(savedFile: File, completedRom: RommRomItem) {
        val currentSettings = preferences.settingsFlow.first()
        val mediaRoot = currentSettings.effectiveMediaPath
        val id = "${completedRom.mappedLocalSlug}::${savedFile.absolutePath}"
        val title = completedRom.name.ifBlank { TitleNormalizer.displayTitleFromFileName(savedFile.name) }

        val savedCoverPath = completedRom.coverUrl?.let { remoteCover ->
            KoreWorkspaceManager.downloadArtworkToEsdeMedia(
                httpClient = container.networkProvider.scraperClient,
                imageUrl = remoteCover,
                mediaRootPath = mediaRoot,
                consoleSlug = completedRom.mappedLocalSlug,
                romFileName = savedFile.name,
                mediaSubfolder = "covers",
                overwrite = false
            ) ?: remoteCover
        }

        val newEntity = GameEntity(
            id = id,
            consoleSlug = completedRom.mappedLocalSlug,
            title = title,
            cleanSearchTitle = TitleNormalizer.normalizeForMatch(title),
            filePath = savedFile.absolutePath,
            fileName = savedFile.name,
            fileSizeBytes = savedFile.length(),
            boxartUrl = savedCoverPath,
            isAndroidApp = false
        )
        dao.upsertGame(newEntity)
        if (newEntity.boxartUrl == null) {
            runCatching { scraper.scrapeSingleGame(newEntity, mediaRootPath = mediaRoot) }
        }
        val esdeName = ConsoleCatalog.esdeFolderNameFor(completedRom.mappedLocalSlug)
        statusBus.post("Downloaded ${completedRom.name} into /$esdeName/")
    }

    private data class LibraryDataSlice(
        val allGames: List<GameEntity>,
        val consoleFolders: List<ConsoleFolderItem>,
        val consoleOverrides: Map<String, ConsoleOverrideEntity>,
        val activeConsoleGames: List<GameEntity>,
        val libraryStats: LocalLibraryStats
    )

    private data class LibraryExtraDataSlice(
        val hiddenEmptyConsoleCount: Int,
        val globalSearchGames: List<GameEntity>,
        val activeShelf: LibraryShelf,
        val collections: List<CollectionEntity>,
        val collectionGameRefs: List<CollectionGameCrossRef>
    )

    private data class LibrarySelectionSlice(
        val selectedConsoleSlug: String?,
        val highlightedConsoleSlug: String?,
        val highlightedGame: GameEntity?,
        val searchQuery: String,
        val sortOrder: GameSortOrder
    )

    private data class LibraryToolsSlice(
        val isScanning: Boolean,
        val installedApps: List<InstalledAppInfo>,
        val missingEmulatorPrompt: MissingEmulatorPrompt?,
        val scrapeProgress: ScrapeProgress,
        val pendingChangePrompt: PendingLibraryChangePrompt?
    )

    private data class EmulatorAndPackSlice(
        val isScanningEmulators: Boolean,
        val inventory: EmulatorInventorySnapshot,
        val obtainiumPack: ObtainiumPackSnapshot,
        val isRefreshingObtainiumPack: Boolean
    )
}
