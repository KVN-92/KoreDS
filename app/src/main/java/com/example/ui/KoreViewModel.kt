package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.launcher.EmulatorLauncher
import com.example.data.launcher.LaunchOutcome
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.data.local.KoreDatabase
import com.example.data.local.KorePreferences
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.remote.LibretroScraper
import com.example.data.remote.RaGameProgressDetail
import com.example.data.remote.RaUserProfile
import com.example.data.remote.RetroAchievementsClient
import com.example.data.remote.RommClient
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.RommPlatform
import com.example.data.remote.RommRomItem
import com.example.data.remote.ScrapeProgress
import com.example.data.scanner.InstalledAppInfo
import com.example.data.scanner.LocalLibraryScanner
import com.example.model.ConsoleCatalog
import com.example.model.ConsoleSystem
import com.example.model.EmulatorPreset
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class KoreTab {
    LOCAL_LIBRARY,
    CLOUD_LIBRARY,
    RETRO_ACHIEVEMENTS,
    SETTINGS
}

enum class GameSortOrder {
    TITLE,
    RECENTLY_PLAYED,
    MOST_PLAYED
}

data class ConsoleFolderItem(
    val system: ConsoleSystem,
    val gameCount: Int,
    val customCoverUri: String?,
    val preferredPresetId: String?,
    val customEmulatorPackage: String?
)

data class MissingEmulatorPrompt(
    val game: GameEntity,
    val recommendedPresets: List<EmulatorPreset>,
    val installedApps: List<InstalledAppInfo>
)

class KoreViewModel(application: Application) : AndroidViewModel(application) {
    private val database = KoreDatabase.getInstance(application)
    private val dao = database.koreDao()
    val preferences = KorePreferences(application)

    private val scanner = LocalLibraryScanner(application, dao)
    private val launcher = EmulatorLauncher(application)
    private val scraper = LibretroScraper(dao)
    private val rommClient = RommClient()
    private val raClient = RetroAchievementsClient(dao)

    // Background scope so lid closure on AYN Thor keeps scraping & downloads alive
    private val backgroundJobsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _currentTab = MutableStateFlow(KoreTab.LOCAL_LIBRARY)
    val currentTab: StateFlow<KoreTab> = _currentTab.asStateFlow()

    private val _selectedConsoleSlug = MutableStateFlow<String?>(null)
    val selectedConsoleSlug: StateFlow<String?> = _selectedConsoleSlug.asStateFlow()

    private val _highlightedConsoleSlug = MutableStateFlow<String?>("nds")
    val highlightedConsoleSlug: StateFlow<String?> = _highlightedConsoleSlug.asStateFlow()

    private val _highlightedGame = MutableStateFlow<GameEntity?>(null)
    val highlightedGame: StateFlow<GameEntity?> = _highlightedGame.asStateFlow()

    private val _highlightedRaDetail = MutableStateFlow<RaGameProgressDetail?>(null)
    val highlightedRaDetail: StateFlow<RaGameProgressDetail?> = _highlightedRaDetail.asStateFlow()

    private val _isLoadingHighlightedRa = MutableStateFlow(false)
    val isLoadingHighlightedRa: StateFlow<Boolean> = _isLoadingHighlightedRa.asStateFlow()

    private var raPreviewJob: Job? = null

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(GameSortOrder.TITLE)
    val sortOrder: StateFlow<GameSortOrder> = _sortOrder.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasAllFilesAccess = MutableStateFlow(scanner.hasAllFilesAccess())
    val hasAllFilesAccess: StateFlow<Boolean> = _hasAllFilesAccess.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _missingEmulatorPrompt = MutableStateFlow<MissingEmulatorPrompt?>(null)
    val missingEmulatorPrompt: StateFlow<MissingEmulatorPrompt?> = _missingEmulatorPrompt.asStateFlow()

    private val _hardwareSecondaryConnected = MutableStateFlow(false)
    val hardwareSecondaryConnected: StateFlow<Boolean> = _hardwareSecondaryConnected.asStateFlow()

    // RomM Cloud State
    private val _rommPlatforms = MutableStateFlow<List<RommPlatform>>(emptyList())
    val rommPlatforms: StateFlow<List<RommPlatform>> = _rommPlatforms.asStateFlow()

    private val _selectedCloudPlatform = MutableStateFlow<RommPlatform?>(null)
    val selectedCloudPlatform: StateFlow<RommPlatform?> = _selectedCloudPlatform.asStateFlow()

    private val _cloudRoms = MutableStateFlow<List<RommRomItem>>(emptyList())
    val cloudRoms: StateFlow<List<RommRomItem>> = _cloudRoms.asStateFlow()

    private val _isCloudLoading = MutableStateFlow(false)
    val isCloudLoading: StateFlow<Boolean> = _isCloudLoading.asStateFlow()

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    // RetroAchievements Tab State
    private val _raProfile = MutableStateFlow<RaUserProfile?>(null)
    val raProfile: StateFlow<RaUserProfile?> = _raProfile.asStateFlow()

    private val _isRaLoading = MutableStateFlow(false)
    val isRaLoading: StateFlow<Boolean> = _isRaLoading.asStateFlow()

    private val _raError = MutableStateFlow<String?>(null)
    val raError: StateFlow<String?> = _raError.asStateFlow()

    val scrapeProgress: StateFlow<ScrapeProgress> = scraper.progress
    val downloads: StateFlow<List<RommDownloadTask>> = rommClient.downloads

    val settings: StateFlow<UserSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(
            rootRomsPath = "/storage/emulated/0/ROMs",
            splitDualScreenSimulator = false,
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
    )

    val allGames: StateFlow<List<GameEntity>> = dao.observeAllGames().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val consoleOverrides: StateFlow<Map<String, ConsoleOverrideEntity>> =
        dao.observeConsoleOverrides()
            .combine(MutableStateFlow(Unit)) { list, _ -> list.associateBy { it.consoleSlug } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyMap()
            )

    val consoleFolders: StateFlow<List<ConsoleFolderItem>> = combine(
        allGames,
        consoleOverrides,
        _searchQuery
    ) { games, overrides, query ->
        val counts = games.groupingBy { it.consoleSlug }.eachCount()
        val items = ConsoleCatalog.systems.map { sys ->
            val ov = overrides[sys.slug]
            ConsoleFolderItem(
                system = sys,
                gameCount = counts[sys.slug] ?: 0,
                customCoverUri = ov?.customCoverUri,
                preferredPresetId = ov?.preferredPresetId,
                customEmulatorPackage = ov?.customEmulatorPackage
            )
        }
        val filtered = if (query.isBlank()) {
            items
        } else {
            items.filter {
                it.system.displayName.contains(query, ignoreCase = true) ||
                    it.system.slug.contains(query, ignoreCase = true) ||
                    it.system.shortBadge.contains(query, ignoreCase = true)
            }
        }
        // Show consoles with games first, keeping canonical order within groups
        filtered.sortedByDescending { it.gameCount > 0 }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeConsoleGames: StateFlow<List<GameEntity>> = combine(
        allGames,
        _selectedConsoleSlug,
        _searchQuery,
        _sortOrder
    ) { games, slug, query, sort ->
        if (slug == null) return@combine emptyList()
        val forConsole = games.filter { it.consoleSlug == slug }
        val filtered = if (query.isBlank()) {
            forConsole
        } else {
            forConsole.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.fileName.contains(query, ignoreCase = true)
            }
        }
        when (sort) {
            GameSortOrder.TITLE -> filtered.sortedBy { it.title.lowercase() }
            GameSortOrder.RECENTLY_PLAYED -> filtered.sortedWith(
                compareByDescending<GameEntity> { it.lastPlayedAt ?: 0L }.thenBy { it.title.lowercase() }
            )
            GameSortOrder.MOST_PLAYED -> filtered.sortedWith(
                compareByDescending<GameEntity> { it.launchCount }.thenBy { it.title.lowercase() }
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            _installedApps.value = scanner.queryLaunchableInstalledApps()
            val currentSettings = preferences.settingsFlow.first()
            refreshStoragePermissionState()
            if (File(currentSettings.rootRomsPath).exists()) {
                scanLibrary(silent = true)
            }
            if (currentSettings.isRommConfigured) {
                refreshRommPlatforms()
            }
            if (currentSettings.isRaConfigured) {
                refreshRetroAchievementsProfile()
            }
        }
    }

    fun refreshStoragePermissionState() {
        _hasAllFilesAccess.value = scanner.hasAllFilesAccess()
    }

    fun setHardwareSecondaryConnected(connected: Boolean) {
        _hardwareSecondaryConnected.value = connected
    }

    fun selectTab(tab: KoreTab) {
        _currentTab.value = tab
    }

    fun cycleTab(delta: Int) {
        val tabs = KoreTab.entries
        val nextIdx = (tabs.indexOf(_currentTab.value) + delta + tabs.size) % tabs.size
        _currentTab.value = tabs[nextIdx]
    }

    fun openConsoleFolder(slug: String) {
        _selectedConsoleSlug.value = slug
        _highlightedConsoleSlug.value = slug
        _searchQuery.value = ""
        val firstGame = allGames.value.firstOrNull { it.consoleSlug == slug }
        onGameHighlighted(firstGame)
    }

    fun closeConsoleFolder() {
        _selectedConsoleSlug.value = null
        _highlightedGame.value = null
        _highlightedRaDetail.value = null
        _searchQuery.value = ""
    }

    fun onConsoleHighlighted(slug: String) {
        _highlightedConsoleSlug.value = slug
    }

    fun onGameHighlighted(game: GameEntity?) {
        _highlightedGame.value = game
        raPreviewJob?.cancel()
        if (game == null) {
            _highlightedRaDetail.value = null
            _isLoadingHighlightedRa.value = false
            return
        }

        val currentSettings = settings.value
        if (!currentSettings.isRaConfigured || game.isAndroidApp) {
            _highlightedRaDetail.value = null
            _isLoadingHighlightedRa.value = false
            return
        }

        raPreviewJob = viewModelScope.launch {
            _isLoadingHighlightedRa.value = true
            val detail = raClient.resolveAndFetchGameProgress(
                game = game,
                username = currentSettings.raUsername,
                apiKey = currentSettings.raApiKey
            ).getOrNull()
            if (_highlightedGame.value?.id == game.id) {
                _highlightedRaDetail.value = detail
                _isLoadingHighlightedRa.value = false
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOrder(order: GameSortOrder) {
        _sortOrder.value = order
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun toggleSplitSimulator() {
        viewModelScope.launch {
            preferences.setSplitSimulator(!settings.value.splitDualScreenSimulator)
        }
    }

    fun setButtonLayout(layout: FaceButtonLayout) {
        viewModelScope.launch { preferences.setButtonLayout(layout) }
    }

    fun setFocusHaptics(enabled: Boolean) {
        viewModelScope.launch { preferences.setFocusHaptics(enabled) }
    }

    fun updateRootPathAndScan(newPath: String) {
        viewModelScope.launch {
            preferences.setRootRomsPath(newPath)
            scanLibrary(silent = false, explicitPath = newPath)
        }
    }

    fun createConsoleFoldersInRoot(explicitPath: String? = null) {
        viewModelScope.launch {
            val targetPath = explicitPath?.trim()?.takeIf { it.isNotBlank() } ?: settings.value.rootRomsPath
            preferences.setRootRomsPath(targetPath)
            scanner.generateConsoleSlugFolders(targetPath)
                .onSuccess { count ->
                    _statusBanner.value = "Ready: $count short-slug console folders verified in $targetPath"
                    scanLibrary(silent = true, explicitPath = targetPath)
                }
                .onFailure { err ->
                    _statusBanner.value = "Could not create folders: ${err.localizedMessage}. Grant storage access first."
                }
        }
    }

    fun scanLibrary(silent: Boolean = false, explicitPath: String? = null) {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            val path = explicitPath ?: settings.value.rootRomsPath
            val report = scanner.scanRootDirectory(path)
            _installedApps.value = scanner.queryLaunchableInstalledApps()
            _isScanning.value = false
            if (!silent) {
                _statusBanner.value = if (!report.rootExists) {
                    "Directory $path not found yet. Tap 'Generate Console Slugs' to create it."
                } else {
                    "Indexed ${report.totalGamesIndexed} games across ${report.consolesMatched} console folders."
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
            val existing = dao.getConsoleOverride(slug)
            dao.upsertConsoleOverride(
                (existing ?: ConsoleOverrideEntity(consoleSlug = slug)).copy(customCoverUri = coverUri)
            )
            _statusBanner.value = "Updated custom cover for ${slug.uppercase()}"
        }
    }

    fun assignEmulatorForConsole(slug: String, presetId: String?, customPackage: String?) {
        viewModelScope.launch {
            val existing = dao.getConsoleOverride(slug)
            dao.upsertConsoleOverride(
                (existing ?: ConsoleOverrideEntity(consoleSlug = slug)).copy(
                    preferredPresetId = presetId,
                    customEmulatorPackage = customPackage
                )
            )
            _statusBanner.value = "Updated default emulator for ${slug.uppercase()}"
        }
    }

    fun assignEmulatorForGameAndLaunch(
        game: GameEntity,
        packageName: String,
        onReleaseSecondaryDisplay: () -> Unit
    ) {
        viewModelScope.launch {
            dao.updateGameEmulatorOverride(game.id, packageName)
            _missingEmulatorPrompt.value = null
            val updated = game.copy(emulatorOverridePackage = packageName)
            launchGame(updated, onReleaseSecondaryDisplay)
        }
    }

    fun openEmulatorPickerForGame(game: GameEntity) {
        viewModelScope.launch {
            if (_installedApps.value.isEmpty()) {
                _installedApps.value = scanner.queryLaunchableInstalledApps()
            }
            _currentTab.value = KoreTab.LOCAL_LIBRARY
            _missingEmulatorPrompt.value = MissingEmulatorPrompt(
                game = game,
                recommendedPresets = ConsoleCatalog.presetsForConsole(game.consoleSlug),
                installedApps = _installedApps.value
            )
        }
    }

    fun dismissMissingEmulatorPrompt() {
        _missingEmulatorPrompt.value = null
    }

    fun launchGame(
        game: GameEntity,
        onReleaseSecondaryDisplay: () -> Unit
    ) {
        viewModelScope.launch {
            val consoleOv = consoleOverrides.value[game.consoleSlug]
            if (_installedApps.value.isEmpty()) {
                _installedApps.value = scanner.queryLaunchableInstalledApps()
            }
            val outcome = launcher.launchGame(
                game = game,
                consoleOverride = consoleOv,
                installedAppsSnapshot = _installedApps.value,
                onReleaseSecondaryDisplay = onReleaseSecondaryDisplay
            )
            when (outcome) {
                is LaunchOutcome.Launched -> {
                    val now = System.currentTimeMillis()
                    dao.recordGameLaunch(game.id, now)
                    _highlightedGame.value = game.copy(
                        lastPlayedAt = now,
                        launchCount = game.launchCount + 1
                    )
                }
                is LaunchOutcome.MissingEmulator -> {
                    _missingEmulatorPrompt.value = MissingEmulatorPrompt(
                        game = outcome.game,
                        recommendedPresets = outcome.recommendedPresets,
                        installedApps = outcome.installedApps
                    )
                }
                is LaunchOutcome.Error -> {
                    _statusBanner.value = outcome.message
                }
            }
        }
    }

    fun scrapeSingleGame(game: GameEntity) {
        backgroundJobsScope.launch {
            _statusBanner.value = "Scraping Libretro cover for ${game.title}…"
            val hit = scraper.scrapeSingleGame(game)
            val refreshed = dao.getGameById(game.id)
            if (_highlightedGame.value?.id == game.id && refreshed != null) {
                _highlightedGame.value = refreshed
            }
            _statusBanner.value = if (hit) {
                "Artwork found on Libretro for ${game.title}"
            } else {
                "No matching No-Intro cover found on Libretro for ${game.title}"
            }
        }
    }

    fun scrapeAllGames(onlyMissing: Boolean, consoleSlugFilter: String? = null) {
        backgroundJobsScope.launch {
            val pool = if (consoleSlugFilter != null) {
                allGames.value.filter { it.consoleSlug == consoleSlugFilter }
            } else {
                allGames.value
            }
            scraper.scrapeGames(pool, onlyMissing = onlyMissing)
            _statusBanner.value = "Libretro scrape finished (${scraper.progress.value.hits} covers matched)."
        }
    }

    // RomM Cloud Actions
    fun loginToRomm(
        baseUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        apiToken: String
    ) {
        viewModelScope.launch {
            _isCloudLoading.value = true
            _cloudError.value = null
            val authResult = when (authMode) {
                RommAuthMode.OAUTH -> rommClient.authenticateOAuthOrBasic(baseUrl, username, password)
                RommAuthMode.API_TOKEN -> rommClient.verifyApiToken(baseUrl, apiToken)
            }

            authResult
                .onSuccess { verifiedHeader ->
                    preferences.saveRommSession(
                        baseUrl = baseUrl,
                        authMode = authMode,
                        username = username,
                        accessToken = if (authMode == RommAuthMode.OAUTH) verifiedHeader else "",
                        apiToken = if (authMode == RommAuthMode.API_TOKEN) verifiedHeader else ""
                    )
                    _statusBanner.value = "Connected to RomM server."
                    refreshRommPlatforms(explicitUrl = baseUrl, explicitToken = verifiedHeader)
                }
                .onFailure { err ->
                    _isCloudLoading.value = false
                    _cloudError.value = err.localizedMessage ?: "RomM authentication failed"
                    _statusBanner.value = _cloudError.value
                }
        }
    }

    fun refreshRommPlatforms(explicitUrl: String? = null, explicitToken: String? = null) {
        viewModelScope.launch {
            val s = settings.value
            val url = explicitUrl ?: s.rommBaseUrl
            val token = explicitToken ?: s.activeRommBearerToken
            if (url.isBlank() || token.isBlank()) return@launch

            _isCloudLoading.value = true
            _cloudError.value = null
            rommClient.fetchPlatforms(url, token)
                .onSuccess { platforms ->
                    _rommPlatforms.value = platforms
                    _isCloudLoading.value = false
                }
                .onFailure { err ->
                    _isCloudLoading.value = false
                    _cloudError.value = err.localizedMessage ?: "Could not load RomM platforms"
                }
        }
    }

    fun openCloudPlatform(platform: RommPlatform) {
        _selectedCloudPlatform.value = platform
        viewModelScope.launch {
            val s = settings.value
            _isCloudLoading.value = true
            _cloudError.value = null
            rommClient.fetchRomsForPlatform(s.rommBaseUrl, s.activeRommBearerToken, platform)
                .onSuccess { roms ->
                    _cloudRoms.value = roms
                    _isCloudLoading.value = false
                }
                .onFailure { err ->
                    _isCloudLoading.value = false
                    _cloudError.value = err.localizedMessage ?: "Failed to load ${platform.name} ROMs"
                }
        }
    }

    fun closeCloudPlatform() {
        _selectedCloudPlatform.value = null
        _cloudRoms.value = emptyList()
    }

    fun downloadRommItem(rom: RommRomItem) {
        val s = settings.value
        if (!s.isRommConfigured) return
        _statusBanner.value = "Queued ${rom.name} → /${rom.mappedLocalSlug}/"
        rommClient.enqueueDownload(
            rawBaseUrl = s.rommBaseUrl,
            authToken = s.activeRommBearerToken,
            rom = rom,
            rootRomsPath = s.rootRomsPath
        ) { savedFile, completedRom ->
            val id = "${completedRom.mappedLocalSlug}::${savedFile.absolutePath}"
            val newEntity = GameEntity(
                id = id,
                consoleSlug = completedRom.mappedLocalSlug,
                title = completedRom.name.ifBlank { TitleNormalizer.displayTitleFromFileName(savedFile.name) },
                cleanSearchTitle = TitleNormalizer.normalizeForMatch(completedRom.name.ifBlank { savedFile.name }),
                filePath = savedFile.absolutePath,
                fileName = savedFile.name,
                fileSizeBytes = savedFile.length(),
                boxartUrl = completedRom.coverUrl,
                isAndroidApp = false
            )
            dao.upsertGame(newEntity)
            if (newEntity.boxartUrl == null) {
                runCatching { scraper.scrapeSingleGame(newEntity) }
            }
            _statusBanner.value = "Downloaded ${completedRom.name} into /${completedRom.mappedLocalSlug}/"
        }
    }

    // RetroAchievements Actions
    fun saveAndSyncRetroAchievements(username: String, apiKey: String) {
        viewModelScope.launch {
            preferences.saveRaCredentials(username, apiKey)
            refreshRetroAchievementsProfile(explicitUser = username, explicitKey = apiKey)
        }
    }

    fun refreshRetroAchievementsProfile(explicitUser: String? = null, explicitKey: String? = null) {
        viewModelScope.launch {
            val s = settings.value
            val user = (explicitUser ?: s.raUsername).trim()
            val key = (explicitKey ?: s.raApiKey).trim()
            if (user.isBlank() || key.isBlank()) return@launch

            _isRaLoading.value = true
            _raError.value = null
            raClient.fetchUserProfileAndProgress(user, key)
                .onSuccess { profile ->
                    _raProfile.value = profile
                    _isRaLoading.value = false
                    _statusBanner.value = "Synced RetroAchievements profile for ${profile.username}"
                    _highlightedGame.value?.let { onGameHighlighted(it) }
                }
                .onFailure { err ->
                    _isRaLoading.value = false
                    _raError.value = err.localizedMessage ?: "RetroAchievements sync failed"
                    _statusBanner.value = _raError.value
                }
        }
    }

    fun clearSavedCredentials() {
        viewModelScope.launch {
            preferences.clearAllCredentials()
            _rommPlatforms.value = emptyList()
            _selectedCloudPlatform.value = null
            _cloudRoms.value = emptyList()
            _raProfile.value = null
            _highlightedRaDetail.value = null
            _statusBanner.value = "Cleared saved RomM and RetroAchievements credentials."
        }
    }

    /**
     * Handles hardware Back navigation across sub-screens before exiting or returning to Home.
     */
    fun handleBackAction(): Boolean {
        return when (_currentTab.value) {
            KoreTab.LOCAL_LIBRARY -> {
                if (_selectedConsoleSlug.value != null) {
                    closeConsoleFolder()
                    true
                } else {
                    false
                }
            }
            KoreTab.CLOUD_LIBRARY -> {
                if (_selectedCloudPlatform.value != null) {
                    closeCloudPlatform()
                    true
                } else {
                    _currentTab.value = KoreTab.LOCAL_LIBRARY
                    true
                }
            }
            KoreTab.RETRO_ACHIEVEMENTS, KoreTab.SETTINGS -> {
                _currentTab.value = KoreTab.LOCAL_LIBRARY
                true
            }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return KoreViewModel(context.applicationContext as Application) as T
                }
            }
    }
}
