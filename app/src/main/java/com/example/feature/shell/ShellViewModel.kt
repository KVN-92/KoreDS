package com.example.feature.shell

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.di.AppContainer
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.data.launcher.LaunchOutcome
import com.example.data.remote.DownloadStatus
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.emulator.EmulatorManagerFilter
import com.example.feature.emulator.EmulatorManagerShortcut
import com.example.service.CompanionMediaState
import com.example.service.CompanionNotificationBridge
import com.example.service.CompanionNotificationItem
import com.example.service.KoreBackgroundSyncService
import com.example.service.KoreNotificationHelper
import com.example.system.DeviceQuickStatus
import com.example.system.VoiceSearchController
import com.example.system.VoiceSearchState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 5 L2/R2-switchable Settings categories keeping D-pad navigation short and ergonomic.
 * GENERAL is the default first tab containing Display & Dual-Screen plus the Permissions Hub.
 */
enum class SettingsCategory(val label: String) {
    GENERAL("General"),
    CONTROLLER("Controller"),
    EMULATORS("Emulators"),
    STORAGE_BACKUP("Storage & Backup"),
    ACCOUNTS("Accounts")
}

@Immutable
data class ShellDialogState(
    val showAllAppsSheet: Boolean = false,
    val showAndroidPickerDialog: Boolean = false,
    val consoleEmulatorDialogSlug: String? = null,
    val customCoverPickerRequestSlug: String? = null,
    val storagePermissionRequestTick: Int = 0,
    val quickActionGameId: String? = null,
    val editingGameId: String? = null,
    val showCollectionsManager: Boolean = false,
    val surpriseMeGameId: String? = null
) {
    val hasAnyModalOpen: Boolean
        get() = showAllAppsSheet ||
            showAndroidPickerDialog ||
            consoleEmulatorDialogSlug != null ||
            quickActionGameId != null ||
            editingGameId != null ||
            showCollectionsManager ||
            surpriseMeGameId != null
}

@Immutable
data class ShellUiState(
    val currentTab: KoreTab = KoreTab.LOCAL_LIBRARY,
    val tabs: List<KoreTabDescriptor> = emptyList(),
    val activeSettingsCategory: SettingsCategory = SettingsCategory.GENERAL,
    val hardwareSecondaryConnected: Boolean = false,
    val isSecondaryOverlayActive: Boolean = false,
    val isSecondaryManuallySleeping: Boolean = false,
    val isCompanionSearchEditing: Boolean = false,
    val showEmulatorManager: Boolean = false,
    val focusedEmulatorManagerSlug: String = "gba",
    val emulatorManagerFilter: EmulatorManagerFilter = EmulatorManagerFilter.ALL,
    val emulatorManagerShortcutEvent: Pair<Long, EmulatorManagerShortcut>? = null,
    val dialogs: ShellDialogState = ShellDialogState(),
    val statusBanner: String? = null,
    val deviceQuickStatus: DeviceQuickStatus = DeviceQuickStatus(),
    val voiceSearchState: VoiceSearchState = VoiceSearchState.Idle
)

/**
 * Owns top-level navigation, 5-tab Settings category cycling, dual-screen hardware link & sleep state,
 * Emulator Manager navigation, locked grid / Companion controller event buses, primary modal dialogs,
 * quick device controls, and background foreground-service notifications.
 */
class ShellViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val appContext = container.appContext
    val permissionsManager = container.permissionsManager
    private val launcher = container.launcher
    private val tabRegistry = container.tabRegistry
    private val statusBus = container.statusBus

    @Volatile
    private var syncServiceRunning: Boolean = false

    private val _currentTab = MutableStateFlow(KoreTab.LOCAL_LIBRARY)
    val currentTab: StateFlow<KoreTab> = _currentTab.asStateFlow()

    private val _activeSettingsCategory = MutableStateFlow(SettingsCategory.GENERAL)
    val activeSettingsCategory: StateFlow<SettingsCategory> = _activeSettingsCategory.asStateFlow()

    private val _hardwareSecondaryConnected = MutableStateFlow(false)
    val hardwareSecondaryConnected: StateFlow<Boolean> = _hardwareSecondaryConnected.asStateFlow()

    private val _isSecondaryOverlayActive = MutableStateFlow(false)
    val isSecondaryOverlayActive: StateFlow<Boolean> = _isSecondaryOverlayActive.asStateFlow()

    private val _isSecondaryManuallySleeping = MutableStateFlow(false)
    val isSecondaryManuallySleeping: StateFlow<Boolean> = _isSecondaryManuallySleeping.asStateFlow()

    private val _isCompanionSearchEditing = MutableStateFlow(false)
    val isCompanionSearchEditing: StateFlow<Boolean> = _isCompanionSearchEditing.asStateFlow()

    private val _showEmulatorManager = MutableStateFlow(false)
    val showEmulatorManager: StateFlow<Boolean> = _showEmulatorManager.asStateFlow()

    private val _focusedEmulatorManagerSlug = MutableStateFlow("gba")
    val focusedEmulatorManagerSlug: StateFlow<String> = _focusedEmulatorManagerSlug.asStateFlow()

    private val _emulatorManagerFilter = MutableStateFlow(EmulatorManagerFilter.ALL)
    val emulatorManagerFilter: StateFlow<EmulatorManagerFilter> = _emulatorManagerFilter.asStateFlow()

    private val _emulatorManagerShortcutEvent =
        MutableStateFlow<Pair<Long, EmulatorManagerShortcut>?>(null)
    val emulatorManagerShortcutEvent: StateFlow<Pair<Long, EmulatorManagerShortcut>?> =
        _emulatorManagerShortcutEvent.asStateFlow()

    private val _dialogs = MutableStateFlow(ShellDialogState())
    val dialogs: StateFlow<ShellDialogState> = _dialogs.asStateFlow()

    private val _deviceQuickStatus = MutableStateFlow(permissionsManager.readQuickStatus())
    val deviceQuickStatus: StateFlow<DeviceQuickStatus> = _deviceQuickStatus.asStateFlow()

    private val _voiceSearchState = MutableStateFlow<VoiceSearchState>(VoiceSearchState.Idle)
    val voiceSearchState: StateFlow<VoiceSearchState> = _voiceSearchState.asStateFlow()

    private val _voiceTranscript = MutableStateFlow<String?>(null)
    val voiceTranscript: StateFlow<String?> = _voiceTranscript.asStateFlow()

    private val _gridNavEvents = MutableSharedFlow<GridNavEvent>(extraBufferCapacity = 24)
    val gridNavEvents: SharedFlow<GridNavEvent> = _gridNavEvents.asSharedFlow()

    private val _companionScrollDelta = MutableSharedFlow<Float>(extraBufferCapacity = 32)
    val companionScrollDelta: SharedFlow<Float> = _companionScrollDelta.asSharedFlow()

    private val _letterJumpEvents = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val letterJumpEvents: SharedFlow<Int> = _letterJumpEvents.asSharedFlow()

    private val _focusSearchRequestTick = MutableStateFlow(0)
    val focusSearchRequestTick: StateFlow<Int> = _focusSearchRequestTick.asStateFlow()

    private val _quickActionBarRequestTick = MutableStateFlow(0)
    val quickActionBarRequestTick: StateFlow<Int> = _quickActionBarRequestTick.asStateFlow()

    private val _companionActivityTick = MutableStateFlow(0L)
    val companionActivityTick: StateFlow<Long> = _companionActivityTick.asStateFlow()

    private val voiceSearchController = VoiceSearchController(
        context = appContext,
        onStateChanged = { state -> _voiceSearchState.value = state },
        onResult = { spoken ->
            _currentTab.value = KoreTab.LOCAL_LIBRARY
            _voiceTranscript.value = spoken
        }
    )

    val statusBanner: StateFlow<String?> = statusBus.statusBanner
    val companionMedia: StateFlow<CompanionMediaState> = CompanionNotificationBridge.mediaState
    val companionNotifications: StateFlow<List<CompanionNotificationItem>> =
        CompanionNotificationBridge.recentNotifications

    private val emulatorManagerSlice = combine(
        _showEmulatorManager,
        _focusedEmulatorManagerSlug,
        _emulatorManagerFilter,
        _emulatorManagerShortcutEvent
    ) { show, focusedSlug, filter, shortcut ->
        EmulatorManagerNavSlice(show, focusedSlug, filter, shortcut)
    }

    private val coreSlice = combine(
        _currentTab,
        _activeSettingsCategory,
        _hardwareSecondaryConnected,
        _isSecondaryOverlayActive,
        combine(_isSecondaryManuallySleeping, _isCompanionSearchEditing) { sleep, edit -> sleep to edit }
    ) { tab, settingsCat, hw, overlay, sleepEdit ->
        ShellCoreSlice(
            tab = tab,
            settingsCategory = settingsCat,
            hardwareConnected = hw,
            overlayActive = overlay,
            secondarySleeping = sleepEdit.first,
            searchEditing = sleepEdit.second
        )
    }

    val uiState: StateFlow<ShellUiState> = combine(
        coreSlice,
        emulatorManagerSlice,
        _dialogs,
        combine(statusBus.statusBanner, _deviceQuickStatus, _voiceSearchState) { banner, quick, voice ->
            ShellStatusSlice(banner, quick, voice)
        }
    ) { core, emuNav, dialogs, status ->
        ShellUiState(
            currentTab = core.tab,
            tabs = tabRegistry.orderedTabs(),
            activeSettingsCategory = core.settingsCategory,
            hardwareSecondaryConnected = core.hardwareConnected,
            isSecondaryOverlayActive = core.overlayActive,
            isSecondaryManuallySleeping = core.secondarySleeping,
            isCompanionSearchEditing = core.searchEditing,
            showEmulatorManager = emuNav.show,
            focusedEmulatorManagerSlug = emuNav.focusedSlug,
            emulatorManagerFilter = emuNav.filter,
            emulatorManagerShortcutEvent = emuNav.shortcutEvent,
            dialogs = dialogs,
            statusBanner = status.banner,
            deviceQuickStatus = status.quickStatus,
            voiceSearchState = status.voiceSearch
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ShellUiState(
            tabs = tabRegistry.orderedTabs(),
            deviceQuickStatus = _deviceQuickStatus.value
        )
    )

    init {
        observeBackgroundSyncJobs()
    }

    private fun observeBackgroundSyncJobs() {
        viewModelScope.launch {
            combine(container.scraper.progress, container.rommClient.downloads) { scrape, dlList ->
                scrape to dlList
            }.collect { (scrape, dlList) ->
                val activeDls = dlList.filter {
                    it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
                }
                when {
                    activeDls.isNotEmpty() -> {
                        val current = activeDls.first()
                        val pct = (current.progressFraction * 100f).toInt().coerceIn(0, 100)
                        syncServiceRunning = true
                        KoreBackgroundSyncService.updateProgress(
                            context = appContext,
                            title = "Downloading ${current.title}",
                            subtitle = if (activeDls.size > 1) {
                                "$pct% • ${activeDls.size} ROMs in queue"
                            } else {
                                "$pct% • Saving to ${current.consoleSlug}"
                            },
                            progress = pct,
                            max = 100,
                            indeterminate = current.totalBytes <= 0L
                        )
                    }
                    scrape.isScraping -> {
                        syncServiceRunning = true
                        KoreBackgroundSyncService.updateProgress(
                            context = appContext,
                            title = "Scraping Libretro Artwork",
                            subtitle = "${scrape.completed}/${scrape.total} • ${scrape.currentTitle}",
                            progress = scrape.completed,
                            max = scrape.total.coerceAtLeast(1),
                            indeterminate = scrape.total <= 0
                        )
                    }
                    syncServiceRunning -> {
                        syncServiceRunning = false
                        KoreBackgroundSyncService.stop(appContext)
                        val completedCount = dlList.count { it.status == DownloadStatus.COMPLETED }
                        if (completedCount > 0) {
                            KoreNotificationHelper.postJobCompletedNotification(
                                context = appContext,
                                title = "KoreDS Downloads Complete",
                                body = "$completedCount ROM(s) downloaded and indexed in your library."
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        voiceSearchController.destroy()
        super.onCleared()
    }

    fun selectTab(
        tab: KoreTab,
        onLeavingSettings: () -> Unit = {},
        onEnteringSettings: () -> Unit = {}
    ) {
        if (tab != KoreTab.SETTINGS) {
            _showEmulatorManager.value = false
            onLeavingSettings()
        }
        if (tab != KoreTab.LOCAL_LIBRARY && _isCompanionSearchEditing.value) {
            _isCompanionSearchEditing.value = false
        }
        _currentTab.value = tab
        notifyCompanionActivity()
        if (tab == KoreTab.SETTINGS) {
            onEnteringSettings()
        }
    }

    fun selectSettingsCategory(category: SettingsCategory) {
        _activeSettingsCategory.value = category
    }

    fun cycleSettingsCategory(delta: Int) {
        val entries = SettingsCategory.entries
        val currentIdx = entries.indexOf(_activeSettingsCategory.value).coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).mod(entries.size)
        _activeSettingsCategory.value = entries[nextIdx]
    }

    fun openEmulatorManager(initialSlug: String? = null) {
        _currentTab.value = KoreTab.SETTINGS
        if (!initialSlug.isNullOrBlank()) {
            _focusedEmulatorManagerSlug.value = initialSlug
        }
        _showEmulatorManager.value = true
    }

    fun closeEmulatorManager() {
        _showEmulatorManager.value = false
    }

    fun setFocusedEmulatorManagerSlug(slug: String) {
        _focusedEmulatorManagerSlug.value = slug
    }

    fun setEmulatorManagerFilter(filter: EmulatorManagerFilter) {
        _emulatorManagerFilter.value = filter
    }

    fun cycleEmulatorManagerFilter(delta: Int) {
        _emulatorManagerFilter.value =
            com.example.feature.emulator.EmulatorManagerDomain.cycleFilter(
                _emulatorManagerFilter.value,
                delta
            )
    }

    fun dispatchEmulatorManagerShortcut(shortcut: EmulatorManagerShortcut) {
        _emulatorManagerShortcutEvent.value = System.nanoTime() to shortcut
    }

    fun consumeEmulatorManagerShortcut() {
        _emulatorManagerShortcutEvent.value = null
    }

    fun emitGridNavEvent(event: GridNavEvent) {
        notifyCompanionActivity()
        _gridNavEvents.tryEmit(event)
    }

    fun emitCompanionScrollDelta(deltaPx: Float) {
        notifyCompanionActivity()
        _companionScrollDelta.tryEmit(deltaPx)
    }

    fun emitLetterJump(delta: Int) {
        notifyCompanionActivity()
        _letterJumpEvents.tryEmit(delta)
    }

    fun requestSearchFocus() {
        _currentTab.value = KoreTab.LOCAL_LIBRARY
        _focusSearchRequestTick.value = _focusSearchRequestTick.value + 1
    }

    fun requestQuickActionBar() {
        _quickActionBarRequestTick.value = _quickActionBarRequestTick.value + 1
    }

    fun notifyCompanionActivity() {
        _companionActivityTick.value = System.currentTimeMillis()
    }

    fun cycleTab(
        delta: Int,
        onLeavingSettings: () -> Unit = {},
        onEnteringSettings: () -> Unit = {}
    ) {
        val next = tabRegistry.cycleTab(_currentTab.value, delta)
        selectTab(next, onLeavingSettings, onEnteringSettings)
    }

    fun supportsWideSidePane(tab: KoreTab): Boolean = tabRegistry.supportsWideSidePane(tab)

    fun setHardwareSecondaryConnected(connected: Boolean) {
        _hardwareSecondaryConnected.value = connected
    }

    fun setSecondaryOverlayActive(active: Boolean) {
        _isSecondaryOverlayActive.value = active
    }

    fun setSecondaryManuallySleeping(sleeping: Boolean) {
        _isSecondaryManuallySleeping.value = sleeping
    }

    fun setCompanionSearchEditing(editing: Boolean) {
        _isCompanionSearchEditing.value = editing
    }

    fun refreshQuickStatus() {
        _deviceQuickStatus.value = permissionsManager.readQuickStatus()
    }

    fun setSystemBrightness(level: Int) {
        if (permissionsManager.setSystemBrightness(level)) {
            _deviceQuickStatus.value = _deviceQuickStatus.value.copy(
                brightnessLevel = level.coerceIn(10, 255)
            )
        }
    }

    fun clearStatusBanner() = statusBus.clear()

    fun openAllAppsSheet(onEnsureAppsLoaded: () -> Unit) {
        onEnsureAppsLoaded()
        _dialogs.value = _dialogs.value.copy(showAllAppsSheet = true)
    }

    fun closeAllAppsSheet() {
        _dialogs.value = _dialogs.value.copy(showAllAppsSheet = false)
    }

    fun openAndroidPickerDialog() {
        _currentTab.value = KoreTab.LOCAL_LIBRARY
        _dialogs.value = _dialogs.value.copy(showAndroidPickerDialog = true)
    }

    fun closeAndroidPickerDialog() {
        _dialogs.value = _dialogs.value.copy(showAndroidPickerDialog = false)
    }

    fun openConsoleEmulatorDialog(slug: String) {
        _currentTab.value = KoreTab.LOCAL_LIBRARY
        _dialogs.value = _dialogs.value.copy(consoleEmulatorDialogSlug = slug)
    }

    fun closeConsoleEmulatorDialog() {
        _dialogs.value = _dialogs.value.copy(consoleEmulatorDialogSlug = null)
    }

    fun openQuickActionSheet(gameId: String) {
        _dialogs.value = _dialogs.value.copy(quickActionGameId = gameId)
    }

    fun closeQuickActionSheet() {
        _dialogs.value = _dialogs.value.copy(quickActionGameId = null)
    }

    fun openGameMetadataEditor(gameId: String) {
        _dialogs.value = _dialogs.value.copy(
            quickActionGameId = null,
            editingGameId = gameId
        )
    }

    fun closeGameMetadataEditor() {
        _dialogs.value = _dialogs.value.copy(editingGameId = null)
    }

    fun openCollectionsManager() {
        _dialogs.value = _dialogs.value.copy(showCollectionsManager = true)
    }

    fun closeCollectionsManager() {
        _dialogs.value = _dialogs.value.copy(showCollectionsManager = false)
    }

    fun openSurpriseMeDialog(gameId: String) {
        _dialogs.value = _dialogs.value.copy(surpriseMeGameId = gameId)
    }

    fun closeSurpriseMeDialog() {
        _dialogs.value = _dialogs.value.copy(surpriseMeGameId = null)
    }

    fun requestCustomCoverPicker(slug: String) {
        _currentTab.value = KoreTab.LOCAL_LIBRARY
        _dialogs.value = _dialogs.value.copy(customCoverPickerRequestSlug = slug)
    }

    fun consumeCustomCoverPickerRequest() {
        _dialogs.value = _dialogs.value.copy(customCoverPickerRequestSlug = null)
    }

    fun requestStoragePermissionFromCompanion() {
        _currentTab.value = KoreTab.LOCAL_LIBRARY
        _dialogs.value = _dialogs.value.copy(
            storagePermissionRequestTick = _dialogs.value.storagePermissionRequestTick + 1
        )
    }

    fun launchInstalledAppFromDrawer(
        app: InstalledAppInfo,
        persistentSecondaryOverlay: Boolean,
        onPrepareSecondaryDisplay: (
            consoleSlug: String,
            allowPersistentOverlay: Boolean,
            forceReleaseSecondScreen: Boolean?
        ) -> Unit
    ) {
        closeAllAppsSheet()
        val outcome = launcher.launchInstalledApp(
            packageName = app.packageName,
            displayLabel = app.label,
            onBeforeStartExternalApp = { _, releasesSecondScreen ->
                onPrepareSecondaryDisplay("android", persistentSecondaryOverlay, releasesSecondScreen)
            }
        )
        if (outcome is LaunchOutcome.Error) {
            statusBus.post(outcome.message)
        }
    }

    fun startVoiceSearch(): Boolean {
        if (!permissionsManager.hasRecordAudioPermission()) return false
        _currentTab.value = KoreTab.LOCAL_LIBRARY
        return voiceSearchController.startListening()
    }

    fun stopVoiceSearch() = voiceSearchController.stopListening()

    fun consumeVoiceTranscript(): String? {
        val value = _voiceTranscript.value
        _voiceTranscript.value = null
        return value
    }

    fun applyVoiceSearchResult(transcript: String, onApplyQuery: (String) -> Unit) {
        val clean = transcript.trim()
        if (clean.isNotBlank()) {
            _currentTab.value = KoreTab.LOCAL_LIBRARY
            onApplyQuery(clean)
        }
        _voiceSearchState.value = VoiceSearchState.Idle
    }

    fun toggleMediaPlayPause() = CompanionNotificationBridge.togglePlayPause()
    fun skipMediaNext() = CompanionNotificationBridge.skipNext()
    fun skipMediaPrevious() = CompanionNotificationBridge.skipPrevious()
    fun dismissCompanionNotification(key: String) =
        CompanionNotificationBridge.dismissNotification(key)

    /**
     * Dismisses shell-owned overlays/dialogs/sub-screens first before delegating back navigation to active tabs.
     */
    fun handleShellLevelBack(): Boolean {
        if (_isCompanionSearchEditing.value) {
            _isCompanionSearchEditing.value = false
            return true
        }
        val d = _dialogs.value
        if (d.editingGameId != null) {
            closeGameMetadataEditor()
            return true
        }
        if (d.quickActionGameId != null) {
            closeQuickActionSheet()
            return true
        }
        if (d.surpriseMeGameId != null) {
            closeSurpriseMeDialog()
            return true
        }
        if (d.showCollectionsManager) {
            closeCollectionsManager()
            return true
        }
        if (d.showAllAppsSheet) {
            closeAllAppsSheet()
            return true
        }
        if (d.showAndroidPickerDialog) {
            closeAndroidPickerDialog()
            return true
        }
        if (d.consoleEmulatorDialogSlug != null) {
            closeConsoleEmulatorDialog()
            return true
        }
        if (_showEmulatorManager.value) {
            closeEmulatorManager()
            return true
        }
        return false
    }

    private data class ShellCoreSlice(
        val tab: KoreTab,
        val settingsCategory: SettingsCategory,
        val hardwareConnected: Boolean,
        val overlayActive: Boolean,
        val secondarySleeping: Boolean,
        val searchEditing: Boolean
    )

    private data class EmulatorManagerNavSlice(
        val show: Boolean,
        val focusedSlug: String,
        val filter: EmulatorManagerFilter,
        val shortcutEvent: Pair<Long, EmulatorManagerShortcut>?
    )

    private data class ShellStatusSlice(
        val banner: String?,
        val quickStatus: DeviceQuickStatus,
        val voiceSearch: VoiceSearchState
    )
}
