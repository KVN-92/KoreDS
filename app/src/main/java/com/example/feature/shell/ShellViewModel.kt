package com.example.feature.shell

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.di.AppContainer
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.data.launcher.LaunchOutcome
import com.example.data.local.DisplayMode
import com.example.data.local.LandscapeTopBarMode
import com.example.data.remote.DownloadStatus
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.emulator.EmulatorManagerFilter
import com.example.feature.emulator.EmulatorManagerShortcut
import com.example.feature.gamecompanion.CompanionSettingsCategory
import com.example.service.CompanionMediaState
import com.example.service.CompanionNotificationBridge
import com.example.service.CompanionNotificationItem
import com.example.service.KoreBackgroundSyncService
import com.example.service.KoreNotificationHelper
import com.example.system.DeviceQuickStatus
import com.example.system.VoiceSearchController
import com.example.system.VoiceSearchState
import com.example.ui.dualscreen.DualScreenController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 10 balanced left-rail Settings categories keeping each pane focused, readable, and fast to scan
 * with D-pad navigation or L1/R1 category stepping.
 */
enum class SettingsCategory(val label: String) {
    DISPLAY("Display"),
    APPEARANCE("Appearance"),
    HOME_HUB("Home Hub"),
    CONTROLLER("Controller & Audio"),
    GAME_COMPANION("Game Companion"),
    EMULATORS("Emulators"),
    STORAGE_ARTWORK("Storage & Artwork"),
    BACKUP_MAINTENANCE("Backup & Tools"),
    PERMISSIONS("Permissions & Home"),
    UPDATES_ABOUT("Updates & About")
}

/**
 * Two-zone focus state for the collapsible 30% White-Ice Settings master-detail layout.
 */
enum class SettingsFocusZone {
    CATEGORY_RAIL,
    CATEGORY_CONTENT
}

/**
 * Page-scoped controller face-button actions (Y = secondary star/pin, X = tertiary quick action/hide/clear).
 */
enum class PageShortcutAction {
    SECONDARY_Y,
    TERTIARY_X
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

enum class ShellInputMode {
    CONTROLLER,
    TOUCH
}

@Immutable
data class LandscapeTopBarState(
    val inputMode: ShellInputMode = ShellInputMode.CONTROLLER,
    val isVisible: Boolean = true,
    val shouldScheduleAutoHide: Boolean = true
)

@Immutable
data class CornerCursorOverlap(
    val bottomLeft: Boolean = false,
    val bottomRight: Boolean = false
)

/**
 * Pure, deterministic state machine governing the landscape floating LB/RB page bar's
 * visibility, touch pinning, controller takeover, and 2.5s idle auto-hide timer.
 */
object LandscapeTopBarStateMachine {
    const val AUTO_HIDE_DELAY_MS: Long = 2_500L

    fun onLandscapeEntered(mode: LandscapeTopBarMode): LandscapeTopBarState = when (mode) {
        LandscapeTopBarMode.ALWAYS_HOVER -> LandscapeTopBarState(
            inputMode = ShellInputMode.CONTROLLER,
            isVisible = true,
            shouldScheduleAutoHide = false
        )
        LandscapeTopBarMode.AUTO,
        LandscapeTopBarMode.ALWAYS_AUTO_HIDE -> LandscapeTopBarState(
            inputMode = ShellInputMode.CONTROLLER,
            isVisible = true,
            shouldScheduleAutoHide = true
        )
    }

    fun onModeChanged(
        current: LandscapeTopBarState,
        mode: LandscapeTopBarMode
    ): LandscapeTopBarState = when (mode) {
        LandscapeTopBarMode.ALWAYS_HOVER -> current.copy(
            isVisible = true,
            shouldScheduleAutoHide = false
        )
        LandscapeTopBarMode.AUTO -> if (current.inputMode == ShellInputMode.TOUCH) {
            current.copy(isVisible = true, shouldScheduleAutoHide = false)
        } else {
            current.copy(isVisible = true, shouldScheduleAutoHide = true)
        }
        LandscapeTopBarMode.ALWAYS_AUTO_HIDE -> current.copy(
            isVisible = true,
            shouldScheduleAutoHide = true
        )
    }

    fun onPrimaryScreenTouched(mode: LandscapeTopBarMode): LandscapeTopBarState = when (mode) {
        LandscapeTopBarMode.ALWAYS_HOVER,
        LandscapeTopBarMode.AUTO -> LandscapeTopBarState(
            inputMode = ShellInputMode.TOUCH,
            isVisible = true,
            shouldScheduleAutoHide = false
        )
        LandscapeTopBarMode.ALWAYS_AUTO_HIDE -> LandscapeTopBarState(
            inputMode = ShellInputMode.TOUCH,
            isVisible = true,
            shouldScheduleAutoHide = true
        )
    }

    fun onControllerTabSwitch(mode: LandscapeTopBarMode): LandscapeTopBarState =
        LandscapeTopBarState(
            inputMode = ShellInputMode.CONTROLLER,
            isVisible = true,
            shouldScheduleAutoHide = mode != LandscapeTopBarMode.ALWAYS_HOVER
        )

    fun onControllerDirectionalInput(mode: LandscapeTopBarMode): LandscapeTopBarState =
        if (mode == LandscapeTopBarMode.ALWAYS_HOVER) {
            LandscapeTopBarState(
                inputMode = ShellInputMode.CONTROLLER,
                isVisible = true,
                shouldScheduleAutoHide = false
            )
        } else {
            LandscapeTopBarState(
                inputMode = ShellInputMode.CONTROLLER,
                isVisible = false,
                shouldScheduleAutoHide = false
            )
        }

    fun onControllerOtherButtonInput(
        current: LandscapeTopBarState,
        mode: LandscapeTopBarMode
    ): LandscapeTopBarState = when (mode) {
        LandscapeTopBarMode.ALWAYS_HOVER -> LandscapeTopBarState(
            inputMode = ShellInputMode.CONTROLLER,
            isVisible = true,
            shouldScheduleAutoHide = false
        )
        LandscapeTopBarMode.AUTO,
        LandscapeTopBarMode.ALWAYS_AUTO_HIDE -> if (current.isVisible) {
            LandscapeTopBarState(
                inputMode = ShellInputMode.CONTROLLER,
                isVisible = true,
                shouldScheduleAutoHide = true
            )
        } else {
            LandscapeTopBarState(
                inputMode = ShellInputMode.CONTROLLER,
                isVisible = false,
                shouldScheduleAutoHide = false
            )
        }
    }

    fun onAutoHideTimerExpired(
        current: LandscapeTopBarState,
        mode: LandscapeTopBarMode
    ): LandscapeTopBarState = when {
        mode == LandscapeTopBarMode.ALWAYS_HOVER -> current.copy(
            isVisible = true,
            shouldScheduleAutoHide = false
        )
        mode == LandscapeTopBarMode.AUTO && current.inputMode == ShellInputMode.TOUCH -> current.copy(
            isVisible = true,
            shouldScheduleAutoHide = false
        )
        else -> current.copy(
            isVisible = false,
            shouldScheduleAutoHide = false
        )
    }
}

@Immutable
data class ShellUiState(
    val currentTab: KoreTab = KoreTab.HOME,
    val tabs: List<KoreTabDescriptor> = emptyList(),
    val activeSettingsCategory: SettingsCategory = SettingsCategory.DISPLAY,
    val settingsFocusZone: SettingsFocusZone = SettingsFocusZone.CATEGORY_RAIL,
    val activeCompanionSettingsCategory: CompanionSettingsCategory = CompanionSettingsCategory.STUDIO,
    val highlightedAndroidPackage: String? = null,
    val physicalHardwareSecondaryConnected: Boolean = false,
    val portraitThorRigActive: Boolean = false,
    val hardwareSecondaryConnected: Boolean = false,
    val isSecondaryOverlayActive: Boolean = false,
    val isSecondaryManuallySleeping: Boolean = false,
    val isSecondaryReleasedForLaunch: Boolean = false,
    val isCompanionSearchEditing: Boolean = false,
    val showEmulatorManager: Boolean = false,
    val focusedEmulatorManagerSlug: String = "gba",
    val emulatorManagerFilter: EmulatorManagerFilter = EmulatorManagerFilter.ALL,
    val emulatorManagerShortcutEvent: Pair<Long, EmulatorManagerShortcut>? = null,
    val dialogs: ShellDialogState = ShellDialogState(),
    val statusBanner: String? = null,
    val deviceQuickStatus: DeviceQuickStatus = DeviceQuickStatus(),
    val voiceSearchState: VoiceSearchState = VoiceSearchState.Idle,
    val activeInputMode: ShellInputMode = ShellInputMode.CONTROLLER,
    val isLandscapePageBarVisible: Boolean = true,
    val areCornerPromptsVisible: Boolean = false,
    val cornerCursorOverlap: CornerCursorOverlap = CornerCursorOverlap(),
    val isQuickSettingsBladeOpen: Boolean = false,
    val hasUnreadBladeNotifications: Boolean = false,
    val notificationEdgePulseTick: Int = 0
)

/**
 * Owns top-level 7-page navigation, two-zone Settings rail/content focus, dual-screen hardware link
 * & sleep state, Emulator Manager navigation, locked grid / Companion controller event buses,
 * primary modal dialogs, quick device controls, and background foreground-service notifications.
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

    private val _currentTab = MutableStateFlow(KoreTab.HOME)
    val currentTab: StateFlow<KoreTab> = _currentTab.asStateFlow()

    private val _activeSettingsCategory = MutableStateFlow(SettingsCategory.DISPLAY)
    val activeSettingsCategory: StateFlow<SettingsCategory> = _activeSettingsCategory.asStateFlow()

    private val _settingsFocusZone = MutableStateFlow(SettingsFocusZone.CATEGORY_RAIL)
    val settingsFocusZone: StateFlow<SettingsFocusZone> = _settingsFocusZone.asStateFlow()

    private val _activeCompanionSettingsCategory = MutableStateFlow(CompanionSettingsCategory.STUDIO)
    val activeCompanionSettingsCategory: StateFlow<CompanionSettingsCategory> =
        _activeCompanionSettingsCategory.asStateFlow()

    private val _highlightedAndroidPackage = MutableStateFlow<String?>(null)
    val highlightedAndroidPackage: StateFlow<String?> = _highlightedAndroidPackage.asStateFlow()

    private data class PageVisibilityFlags(
        val showApps: Boolean = true,
        val showCloud: Boolean = true,
        val showTrophies: Boolean = true,
        val showDownloads: Boolean = true
    )

    private val pageVisibilityFlags: StateFlow<PageVisibilityFlags> = container.preferences.settingsFlow
        .map {
            PageVisibilityFlags(
                showApps = it.showAppsPage,
                showCloud = it.showCloudPage,
                showTrophies = it.showTrophiesPage,
                showDownloads = it.showDownloadsPage
            )
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = PageVisibilityFlags()
        )

    private val _hardwareSecondaryConnected = MutableStateFlow(false)
    val hardwareSecondaryConnected: StateFlow<Boolean> = _hardwareSecondaryConnected.asStateFlow()

    private val _portraitThorRigActive = MutableStateFlow(false)
    val portraitThorRigActive: StateFlow<Boolean> = _portraitThorRigActive.asStateFlow()

    val effectiveHardwareSecondaryConnected: Boolean
        get() = _hardwareSecondaryConnected.value || _portraitThorRigActive.value

    private val _isSecondaryOverlayActive = MutableStateFlow(false)
    val isSecondaryOverlayActive: StateFlow<Boolean> = _isSecondaryOverlayActive.asStateFlow()

    private val _isSecondaryManuallySleeping = MutableStateFlow(false)
    val isSecondaryManuallySleeping: StateFlow<Boolean> = _isSecondaryManuallySleeping.asStateFlow()

    private val _isSecondaryReleasedForLaunch = MutableStateFlow(false)
    val isSecondaryReleasedForLaunch: StateFlow<Boolean> = _isSecondaryReleasedForLaunch.asStateFlow()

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

    private val _hasInlineModalOpen = MutableStateFlow(false)
    val hasInlineModalOpen: StateFlow<Boolean> = _hasInlineModalOpen.asStateFlow()
    private var inlineModalDismissHandler: (() -> Boolean)? = null
    private var emulatorManagerSubBackHandler: (() -> Boolean)? = null

    private val _deviceQuickStatus = MutableStateFlow(permissionsManager.readQuickStatus())
    val deviceQuickStatus: StateFlow<DeviceQuickStatus> = _deviceQuickStatus.asStateFlow()

    private val _voiceSearchState = MutableStateFlow<VoiceSearchState>(VoiceSearchState.Idle)
    val voiceSearchState: StateFlow<VoiceSearchState> = _voiceSearchState.asStateFlow()

    private val _voiceTranscript = MutableStateFlow<String?>(null)
    val voiceTranscript: StateFlow<String?> = _voiceTranscript.asStateFlow()

    private val _gridNavEvents = MutableSharedFlow<GridNavEvent>(extraBufferCapacity = 24)
    val gridNavEvents: SharedFlow<GridNavEvent> = _gridNavEvents.asSharedFlow()

    private val _lastNavDirectionImpulse = MutableStateFlow(com.example.ui.theme.NavDirectionImpulse())
    val lastNavDirectionImpulse: StateFlow<com.example.ui.theme.NavDirectionImpulse> =
        _lastNavDirectionImpulse.asStateFlow()

    private val _settingsNavEvents = MutableSharedFlow<GridNavEvent>(extraBufferCapacity = 24)
    val settingsNavEvents: SharedFlow<GridNavEvent> = _settingsNavEvents.asSharedFlow()

    private val _whatsNewNavEvents = MutableSharedFlow<GridNavEvent>(extraBufferCapacity = 16)
    val whatsNewNavEvents: SharedFlow<GridNavEvent> = _whatsNewNavEvents.asSharedFlow()

    private val _onboardingNavEvents = MutableSharedFlow<GridNavEvent>(extraBufferCapacity = 32)
    val onboardingNavEvents: SharedFlow<GridNavEvent> = _onboardingNavEvents.asSharedFlow()

    private val _pageShortcutEvents = MutableSharedFlow<PageShortcutAction>(extraBufferCapacity = 12)
    val pageShortcutEvents: SharedFlow<PageShortcutAction> = _pageShortcutEvents.asSharedFlow()

    private val _isSettingsTextEditing = MutableStateFlow(false)
    val isSettingsTextEditing: StateFlow<Boolean> = _isSettingsTextEditing.asStateFlow()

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

    private val _landscapeTopBarState = MutableStateFlow(LandscapeTopBarState())
    private var landscapeAutoHideJob: Job? = null

    private val _areCornerPromptsVisible = MutableStateFlow(false)
    val areCornerPromptsVisible: StateFlow<Boolean> = _areCornerPromptsVisible.asStateFlow()

    private val _cornerCursorOverlap = MutableStateFlow(CornerCursorOverlap())
    val cornerCursorOverlap: StateFlow<CornerCursorOverlap> = _cornerCursorOverlap.asStateFlow()

    private val _isQuickSettingsBladeOpen = MutableStateFlow(false)
    val isQuickSettingsBladeOpen: StateFlow<Boolean> = _isQuickSettingsBladeOpen.asStateFlow()

    private val _hasUnreadBladeNotifications = MutableStateFlow(false)
    val hasUnreadBladeNotifications: StateFlow<Boolean> = _hasUnreadBladeNotifications.asStateFlow()

    private val _notificationEdgePulseTick = MutableStateFlow(0)
    val notificationEdgePulseTick: StateFlow<Int> = _notificationEdgePulseTick.asStateFlow()

    private val _bladeNavEvents = MutableSharedFlow<GridNavEvent>(extraBufferCapacity = 24)
    val bladeNavEvents: SharedFlow<GridNavEvent> = _bladeNavEvents.asSharedFlow()

    private var seenNotificationKeys: Set<String> = emptySet()

    private var cornerPromptsIdleJob: Job? = null

    private val voiceSearchController = VoiceSearchController(
        context = appContext,
        onStateChanged = { state -> _voiceSearchState.value = state },
        onResult = { spoken ->
            if (_currentTab.value != KoreTab.HOME && _currentTab.value != KoreTab.LOCAL_LIBRARY) {
                _currentTab.value = KoreTab.HOME
            }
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

    private val secondaryFlagsSlice = combine(
        _portraitThorRigActive,
        _isSecondaryManuallySleeping,
        _isSecondaryReleasedForLaunch,
        _isCompanionSearchEditing,
        _highlightedAndroidPackage
    ) { thorRig, sleep, released, edit, androidPkg ->
        SecondaryFlagsSlice(
            portraitThorRigActive = thorRig,
            secondarySleeping = sleep,
            releasedForLaunch = released,
            searchEditing = edit,
            highlightedAndroidPackage = androidPkg
        )
    }

    private val settingsNavSlice = combine(
        _activeSettingsCategory,
        _settingsFocusZone,
        _activeCompanionSettingsCategory,
        pageVisibilityFlags
    ) { cat, zone, compCat, visFlags ->
        SettingsNavSlice(cat, zone, compCat, visFlags)
    }

    private val coreSlice = combine(
        _currentTab,
        settingsNavSlice,
        _hardwareSecondaryConnected,
        _isSecondaryOverlayActive,
        secondaryFlagsSlice
    ) { tab, settingsSlice, hw, overlay, flags ->
        ShellCoreSlice(
            tab = tab,
            settingsCategory = settingsSlice.settingsCategory,
            settingsFocusZone = settingsSlice.settingsFocusZone,
            companionSettingsCategory = settingsSlice.companionSettingsCategory,
            showAppsPage = settingsSlice.visFlags.showApps,
            showCloudPage = settingsSlice.visFlags.showCloud,
            showTrophiesPage = settingsSlice.visFlags.showTrophies,
            showDownloadsPage = settingsSlice.visFlags.showDownloads,
            highlightedAndroidPackage = flags.highlightedAndroidPackage,
            physicalHardwareConnected = hw,
            portraitThorRigActive = flags.portraitThorRigActive,
            overlayActive = overlay,
            secondarySleeping = flags.secondarySleeping,
            releasedForLaunch = flags.releasedForLaunch,
            searchEditing = flags.searchEditing
        )
    }

    private val quickBladeSlice = combine(
        _isQuickSettingsBladeOpen,
        _hasUnreadBladeNotifications,
        _notificationEdgePulseTick
    ) { isOpen, hasUnread, pulseTick ->
        QuickBladeSlice(isOpen, hasUnread, pulseTick)
    }

    val uiState: StateFlow<ShellUiState> = combine(
        coreSlice,
        emulatorManagerSlice,
        _dialogs,
        combine(statusBus.statusBanner, _deviceQuickStatus, _voiceSearchState) { banner, quick, voice ->
            ShellStatusSlice(banner, quick, voice)
        },
        combine(_landscapeTopBarState, _areCornerPromptsVisible, _cornerCursorOverlap, quickBladeSlice) { topBar, cornersVisible, overlap, blade ->
            ChromeHudSlice(topBar, cornersVisible, overlap, blade)
        }
    ) { core, emuNav, dialogs, status, chromeHud ->
        ShellUiState(
            currentTab = core.tab,
            tabs = tabRegistry.visibleTabs(
                showAppsPage = core.showAppsPage,
                showCloudPage = core.showCloudPage,
                showTrophiesPage = core.showTrophiesPage,
                showDownloadsPage = core.showDownloadsPage
            ),
            activeSettingsCategory = core.settingsCategory,
            settingsFocusZone = core.settingsFocusZone,
            activeCompanionSettingsCategory = core.companionSettingsCategory,
            highlightedAndroidPackage = core.highlightedAndroidPackage,
            physicalHardwareSecondaryConnected = core.physicalHardwareConnected,
            portraitThorRigActive = core.portraitThorRigActive,
            hardwareSecondaryConnected = core.physicalHardwareConnected || core.portraitThorRigActive,
            isSecondaryOverlayActive = core.overlayActive,
            isSecondaryManuallySleeping = core.secondarySleeping,
            isSecondaryReleasedForLaunch = core.releasedForLaunch,
            isCompanionSearchEditing = core.searchEditing,
            showEmulatorManager = emuNav.show,
            focusedEmulatorManagerSlug = emuNav.focusedSlug,
            emulatorManagerFilter = emuNav.filter,
            emulatorManagerShortcutEvent = emuNav.shortcutEvent,
            dialogs = dialogs,
            statusBanner = status.banner,
            deviceQuickStatus = status.quickStatus,
            voiceSearchState = status.voiceSearch,
            activeInputMode = chromeHud.topBar.inputMode,
            isLandscapePageBarVisible = chromeHud.topBar.isVisible,
            areCornerPromptsVisible = chromeHud.cornersVisible,
            cornerCursorOverlap = chromeHud.overlap,
            isQuickSettingsBladeOpen = chromeHud.blade.isOpen,
            hasUnreadBladeNotifications = chromeHud.blade.hasUnread,
            notificationEdgePulseTick = chromeHud.blade.pulseTick
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ShellUiState(
            tabs = tabRegistry.visibleTabs(),
            deviceQuickStatus = _deviceQuickStatus.value
        )
    )

    init {
        observeBackgroundSyncJobs()
        observeHiddenOptionalTabs()
        observeBladeNotificationSignals()
        onUserActivityForCornerPrompts()
    }

    private fun observeBladeNotificationSignals() {
        viewModelScope.launch {
            combine(
                companionNotifications,
                container.preferences.settingsFlow.map { it.showCompanionTicker }.distinctUntilChanged()
            ) { items, tickerEnabled ->
                items to tickerEnabled
            }.collect { (items, tickerEnabled) ->
                if (!tickerEnabled || items.isEmpty()) {
                    seenNotificationKeys = items.map { it.key }.toSet()
                    _hasUnreadBladeNotifications.value = false
                    return@collect
                }
                val currentKeys = items.map { it.key }.toSet()
                val newKeys = currentKeys - seenNotificationKeys
                if (_isQuickSettingsBladeOpen.value) {
                    seenNotificationKeys = currentKeys
                    _hasUnreadBladeNotifications.value = false
                } else if (newKeys.isNotEmpty()) {
                    seenNotificationKeys = seenNotificationKeys + newKeys
                    _hasUnreadBladeNotifications.value = true
                    _notificationEdgePulseTick.value = _notificationEdgePulseTick.value + 1
                }
            }
        }
    }

    private fun observeHiddenOptionalTabs() {
        viewModelScope.launch {
            pageVisibilityFlags.collect { flags ->
                val shouldBounce = when (_currentTab.value) {
                    KoreTab.ANDROID_APPS -> !flags.showApps
                    KoreTab.CLOUD_LIBRARY -> !flags.showCloud
                    KoreTab.RETRO_ACHIEVEMENTS -> !flags.showTrophies
                    KoreTab.DOWNLOADS -> !flags.showDownloads
                    else -> false
                }
                if (shouldBounce) {
                    _currentTab.value = KoreTab.HOME
                }
            }
        }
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
            _isSettingsTextEditing.value = false
            onLeavingSettings()
        } else if (!_showEmulatorManager.value) {
            _settingsFocusZone.value = SettingsFocusZone.CATEGORY_RAIL
        }
        _isCompanionSearchEditing.value = false
        _focusSearchRequestTick.value = 0
        _quickActionBarRequestTick.value = 0
        if (tab != KoreTab.ANDROID_APPS && tab != KoreTab.HOME) {
            _highlightedAndroidPackage.value = null
        }
        _cornerCursorOverlap.value = CornerCursorOverlap()
        _currentTab.value = tab
        notifyCompanionActivity()
        onUserActivityForCornerPrompts()
        if (tab == KoreTab.SETTINGS) {
            onEnteringSettings()
        }
    }

    fun selectSettingsCategory(category: SettingsCategory) {
        _isSettingsTextEditing.value = false
        _cornerCursorOverlap.value = CornerCursorOverlap()
        _activeSettingsCategory.value = category
        onUserActivityForCornerPrompts()
    }

    fun setSettingsFocusZone(zone: SettingsFocusZone) {
        if (zone == SettingsFocusZone.CATEGORY_RAIL) {
            _isSettingsTextEditing.value = false
        }
        _settingsFocusZone.value = zone
        onUserActivityForCornerPrompts()
    }

    fun selectCompanionSettingsCategory(category: CompanionSettingsCategory) {
        _isSettingsTextEditing.value = false
        _activeCompanionSettingsCategory.value = category
        onUserActivityForCornerPrompts()
    }

    /**
     * Steps the Game Companion Settings top pill bar left/right via LB/RB with hard-stop boundaries.
     *
     * @return true if already at the first/last pill so callers can play a boundary thud.
     */
    fun cycleCompanionSettingsCategory(delta: Int): Boolean {
        val entries = CompanionSettingsCategory.entries
        val curIdx = entries.indexOf(_activeCompanionSettingsCategory.value).coerceAtLeast(0)
        val nextIdx = (curIdx + delta).coerceIn(0, entries.lastIndex)
        if (nextIdx == curIdx) return true
        _isSettingsTextEditing.value = false
        _activeCompanionSettingsCategory.value = entries[nextIdx]
        onUserActivityForCornerPrompts()
        return false
    }

    fun setHighlightedAndroidPackage(packageName: String?) {
        _highlightedAndroidPackage.value = packageName
    }

    fun cycleSettingsCategory(delta: Int) {
        val entries = SettingsCategory.entries
        val currentIdx = entries.indexOf(_activeSettingsCategory.value).coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).coerceIn(0, entries.lastIndex)
        _isSettingsTextEditing.value = false
        _cornerCursorOverlap.value = CornerCursorOverlap()
        _activeSettingsCategory.value = entries[nextIdx]
        onUserActivityForCornerPrompts()
    }

    fun openEmulatorManager(initialSlug: String? = null) {
        _focusSearchRequestTick.value = 0
        _quickActionBarRequestTick.value = 0
        _currentTab.value = KoreTab.SETTINGS
        _activeSettingsCategory.value = SettingsCategory.EMULATORS
        _settingsFocusZone.value = SettingsFocusZone.CATEGORY_CONTENT
        if (!initialSlug.isNullOrBlank()) {
            _focusedEmulatorManagerSlug.value = initialSlug
        }
        _showEmulatorManager.value = true
    }

    fun closeEmulatorManager() {
        emulatorManagerSubBackHandler = null
        _focusSearchRequestTick.value = 0
        _quickActionBarRequestTick.value = 0
        _showEmulatorManager.value = false
        _activeSettingsCategory.value = SettingsCategory.EMULATORS
        _settingsFocusZone.value = SettingsFocusZone.CATEGORY_CONTENT
    }

    fun updateEmulatorManagerBackHandler(onSubBack: (() -> Boolean)?) {
        emulatorManagerSubBackHandler = onSubBack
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
        val dir = when (event) {
            GridNavEvent.MOVE_LEFT -> com.example.ui.theme.NavDirection.LEFT
            GridNavEvent.MOVE_RIGHT -> com.example.ui.theme.NavDirection.RIGHT
            GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> com.example.ui.theme.NavDirection.UP
            GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> com.example.ui.theme.NavDirection.DOWN
            GridNavEvent.CONFIRM -> null
        }
        if (dir != null) {
            val prev = _lastNavDirectionImpulse.value
            _lastNavDirectionImpulse.value = com.example.ui.theme.NavDirectionImpulse(
                direction = dir,
                seq = prev.seq + 1L
            )
        }
        notifyCompanionActivity()
        onUserActivityForCornerPrompts()
        _gridNavEvents.tryEmit(event)
    }

    fun emitSettingsNavEvent(event: GridNavEvent) {
        notifyCompanionActivity()
        onUserActivityForCornerPrompts()
        _settingsNavEvents.tryEmit(event)
    }

    fun emitWhatsNewNavEvent(event: GridNavEvent) {
        notifyCompanionActivity()
        onUserActivityForCornerPrompts()
        _whatsNewNavEvents.tryEmit(event)
    }

    fun emitOnboardingNavEvent(event: GridNavEvent) {
        onUserActivityForCornerPrompts()
        _onboardingNavEvents.tryEmit(event)
    }

    fun emitPageShortcut(action: PageShortcutAction) {
        notifyCompanionActivity()
        onUserActivityForCornerPrompts()
        _pageShortcutEvents.tryEmit(action)
    }

    fun setSettingsTextEditing(editing: Boolean) {
        _isSettingsTextEditing.value = editing
        onUserActivityForCornerPrompts()
    }

    fun updateCornerCursorOverlap(bottomLeft: Boolean, bottomRight: Boolean) {
        val next = CornerCursorOverlap(bottomLeft = bottomLeft, bottomRight = bottomRight)
        if (_cornerCursorOverlap.value != next) {
            _cornerCursorOverlap.value = next
        }
    }

    /**
     * Immediately hides the floating bottom-left and bottom-right corner glyphs on any activity
     * and schedules them to reappear after 0.6 seconds (600ms) ONLY while in CONTROLLER mode.
     * In TOUCH mode, corner controller glyphs stay completely hidden.
     */
    fun onUserActivityForCornerPrompts() {
        _areCornerPromptsVisible.value = false
        cornerPromptsIdleJob?.cancel()
        cornerPromptsIdleJob = null
        if (_landscapeTopBarState.value.inputMode != ShellInputMode.CONTROLLER) {
            return
        }
        cornerPromptsIdleJob = viewModelScope.launch {
            delay(CORNER_PROMPTS_IDLE_DELAY_MS)
            if (_landscapeTopBarState.value.inputMode == ShellInputMode.CONTROLLER) {
                _areCornerPromptsVisible.value = true
            }
        }
    }

    fun emitCompanionScrollDelta(deltaPx: Float) {
        notifyCompanionActivity()
        onUserActivityForCornerPrompts()
        _companionScrollDelta.tryEmit(deltaPx)
    }

    fun emitLetterJump(delta: Int) {
        notifyCompanionActivity()
        onUserActivityForCornerPrompts()
        _letterJumpEvents.tryEmit(delta)
    }

    fun requestSearchFocus() {
        if (_currentTab.value != KoreTab.HOME &&
            _currentTab.value != KoreTab.LOCAL_LIBRARY &&
            _currentTab.value != KoreTab.ANDROID_APPS
        ) {
            _currentTab.value = KoreTab.HOME
        }
        onUserActivityForCornerPrompts()
        _focusSearchRequestTick.value = _focusSearchRequestTick.value + 1
    }

    fun requestQuickActionBar() {
        onUserActivityForCornerPrompts()
        _quickActionBarRequestTick.value = _quickActionBarRequestTick.value + 1
    }

    fun notifyCompanionActivity() {
        _companionActivityTick.value = System.currentTimeMillis()
    }

    private fun applyLandscapeTopBarState(
        next: LandscapeTopBarState,
        mode: LandscapeTopBarMode
    ) {
        val current = _landscapeTopBarState.value
        if (next == current && !next.shouldScheduleAutoHide) {
            return
        }
        landscapeAutoHideJob?.cancel()
        landscapeAutoHideJob = null
        _landscapeTopBarState.value = next
        if (next.shouldScheduleAutoHide) {
            landscapeAutoHideJob = viewModelScope.launch {
                delay(LandscapeTopBarStateMachine.AUTO_HIDE_DELAY_MS)
                _landscapeTopBarState.value = LandscapeTopBarStateMachine.onAutoHideTimerExpired(
                    current = _landscapeTopBarState.value,
                    mode = mode
                )
            }
        }
    }

    fun onLandscapeEntered(mode: LandscapeTopBarMode) {
        applyLandscapeTopBarState(
            next = LandscapeTopBarStateMachine.onLandscapeEntered(mode),
            mode = mode
        )
    }

    fun onPrimaryScreenTouched(mode: LandscapeTopBarMode) {
        applyLandscapeTopBarState(
            next = LandscapeTopBarStateMachine.onPrimaryScreenTouched(mode),
            mode = mode
        )
        // Touch mode strictly hides bottom controller button glyphs until gamepad input resumes
        _areCornerPromptsVisible.value = false
        cornerPromptsIdleJob?.cancel()
        cornerPromptsIdleJob = null
    }

    fun onControllerDirectionalInput(mode: LandscapeTopBarMode) {
        applyLandscapeTopBarState(
            next = LandscapeTopBarStateMachine.onControllerDirectionalInput(mode),
            mode = mode
        )
        onUserActivityForCornerPrompts()
    }

    fun onControllerOtherButtonInput(mode: LandscapeTopBarMode) {
        applyLandscapeTopBarState(
            next = LandscapeTopBarStateMachine.onControllerOtherButtonInput(
                current = _landscapeTopBarState.value,
                mode = mode
            ),
            mode = mode
        )
        onUserActivityForCornerPrompts()
    }

    /**
     * Switches top-level tabs with LB/RB using hard-stop boundaries (no wrap-around).
     * Respects optional Cloud/Trophies page visibility switches.
     *
     * @return true if the user hit the first or last visible tab boundary so callers can trigger an edge thud.
     */
    fun cycleTabWithBoundary(
        delta: Int,
        landscapeTopBarMode: LandscapeTopBarMode = LandscapeTopBarMode.AUTO,
        onLeavingSettings: () -> Unit = {},
        onEnteringSettings: () -> Unit = {}
    ): Boolean {
        applyLandscapeTopBarState(
            next = LandscapeTopBarStateMachine.onControllerTabSwitch(landscapeTopBarMode),
            mode = landscapeTopBarMode
        )
        val flags = pageVisibilityFlags.value
        val result = tabRegistry.cycleTabWithBoundary(
            current = _currentTab.value,
            delta = delta,
            showAppsPage = flags.showApps,
            showCloudPage = flags.showCloud,
            showTrophiesPage = flags.showTrophies,
            showDownloadsPage = flags.showDownloads
        )
        if (!result.hitBoundary) {
            selectTab(result.targetTab, onLeavingSettings, onEnteringSettings)
        }
        return result.hitBoundary
    }

    fun cycleTab(
        delta: Int,
        onLeavingSettings: () -> Unit = {},
        onEnteringSettings: () -> Unit = {}
    ) {
        cycleTabWithBoundary(
            delta = delta,
            onLeavingSettings = onLeavingSettings,
            onEnteringSettings = onEnteringSettings
        )
    }

    fun setHardwareSecondaryConnected(connected: Boolean) {
        _hardwareSecondaryConnected.value = connected
        if (connected) {
            _isSecondaryReleasedForLaunch.value = false
        }
    }

    fun setPortraitThorRigActive(active: Boolean) {
        val previous = _portraitThorRigActive.value
        if (previous == active) return
        _portraitThorRigActive.value = active
        if (!active && !_hardwareSecondaryConnected.value) {
            _isSecondaryReleasedForLaunch.value = false
            _isSecondaryOverlayActive.value = false
            _isSecondaryManuallySleeping.value = false
        }
    }

    fun setSecondaryOverlayActive(active: Boolean) {
        _isSecondaryOverlayActive.value = active
    }

    fun setSecondaryManuallySleeping(sleeping: Boolean) {
        _isSecondaryManuallySleeping.value = sleeping
    }

    fun toggleManualSleepWithPortraitSimFallback(onToggleHardware: () -> Unit) {
        if (_hardwareSecondaryConnected.value) {
            onToggleHardware()
        } else if (_portraitThorRigActive.value) {
            val nextSleeping = !_isSecondaryManuallySleeping.value
            _isSecondaryManuallySleeping.value = nextSleeping
            if (nextSleeping) {
                _isSecondaryOverlayActive.value = false
                _isSecondaryReleasedForLaunch.value = false
            }
            notifyCompanionActivity()
        }
    }

    fun simulatePrepareSecondaryForLaunch(
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean?,
        displayMode: DisplayMode
    ) {
        if (!_portraitThorRigActive.value || _hardwareSecondaryConnected.value) return
        val releaseSecondScreen = forceReleaseSecondScreen
            ?: DualScreenController.isDualScreenConsole(consoleSlug)
        val dualAllowed = displayMode != DisplayMode.SINGLE_SCREEN
        if (dualAllowed && allowPersistentOverlay && !releaseSecondScreen) {
            _isSecondaryManuallySleeping.value = false
            _isSecondaryReleasedForLaunch.value = false
            _isSecondaryOverlayActive.value = true
        } else {
            _isSecondaryOverlayActive.value = false
            _isSecondaryReleasedForLaunch.value = true
        }
    }

    fun reclaimSimulatedSecondaryDisplay() {
        _isSecondaryManuallySleeping.value = false
        _isSecondaryReleasedForLaunch.value = false
        _isSecondaryOverlayActive.value = false
        notifyCompanionActivity()
    }

    fun setCompanionSearchEditing(editing: Boolean) {
        _isCompanionSearchEditing.value = editing
    }

    fun openQuickSettingsBlade() {
        refreshQuickStatus()
        seenNotificationKeys = companionNotifications.value.map { it.key }.toSet()
        _hasUnreadBladeNotifications.value = false
        _isQuickSettingsBladeOpen.value = true
        onUserActivityForCornerPrompts()
    }

    fun closeQuickSettingsBlade() {
        _isQuickSettingsBladeOpen.value = false
        onUserActivityForCornerPrompts()
    }

    fun toggleQuickSettingsBlade() {
        if (_isQuickSettingsBladeOpen.value) {
            closeQuickSettingsBlade()
        } else {
            openQuickSettingsBlade()
        }
    }

    fun emitBladeNavEvent(event: GridNavEvent) {
        onUserActivityForCornerPrompts()
        _bladeNavEvents.tryEmit(event)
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

    fun stepSystemBrightness(deltaPercent: Int) {
        val currentPct = ((_deviceQuickStatus.value.brightnessLevel / 255f) * 100f).toInt()
        val nextPct = (currentPct + deltaPercent).coerceIn(4, 100)
        val nextRaw = ((nextPct / 100f) * 255f).toInt().coerceIn(10, 255)
        setSystemBrightness(nextRaw)
    }

    fun setMediaVolumePercent(percent: Int) {
        val (appliedPercent, muted) = permissionsManager.setMediaVolumePercent(percent)
        _deviceQuickStatus.value = _deviceQuickStatus.value.copy(
            mediaVolumePercent = appliedPercent,
            isMediaMuted = muted
        )
    }

    fun stepMediaVolume(deltaPercent: Int) {
        val nextPct = (_deviceQuickStatus.value.mediaVolumePercent + deltaPercent).coerceIn(0, 100)
        setMediaVolumePercent(nextPct)
    }

    fun toggleMediaMute() {
        val (appliedPercent, muted) = permissionsManager.toggleMediaMute()
        _deviceQuickStatus.value = _deviceQuickStatus.value.copy(
            mediaVolumePercent = appliedPercent,
            isMediaMuted = muted
        )
    }

    fun closeAllAppsSheet() {
        _dialogs.value = _dialogs.value.copy(showAllAppsSheet = false)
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
            statusBus.postInline("android_apps", outcome.message, isError = true)
        }
    }

    fun startVoiceSearch(): Boolean {
        if (!permissionsManager.hasRecordAudioPermission()) return false
        if (_currentTab.value != KoreTab.HOME && _currentTab.value != KoreTab.LOCAL_LIBRARY) {
            _currentTab.value = KoreTab.HOME
        }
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
            if (_currentTab.value != KoreTab.HOME && _currentTab.value != KoreTab.LOCAL_LIBRARY) {
                _currentTab.value = KoreTab.HOME
            }
            onApplyQuery(clean)
        }
        _voiceSearchState.value = VoiceSearchState.Idle
    }

    fun toggleMediaPlayPause() = CompanionNotificationBridge.togglePlayPause()
    fun skipMediaNext() = CompanionNotificationBridge.skipNext()
    fun skipMediaPrevious() = CompanionNotificationBridge.skipPrevious()
    fun dismissCompanionNotification(key: String) {
        CompanionNotificationBridge.dismissNotification(key)
        if (companionNotifications.value.isEmpty()) {
            _hasUnreadBladeNotifications.value = false
        }
    }

    fun clearAllCompanionNotifications() {
        CompanionNotificationBridge.clearNotificationsOnly()
        seenNotificationKeys = emptySet()
        _hasUnreadBladeNotifications.value = false
    }

    fun updateInlineModalHostState(hasActiveModal: Boolean, onDismissTop: (() -> Boolean)?) {
        _hasInlineModalOpen.value = hasActiveModal
        inlineModalDismissHandler = if (hasActiveModal) onDismissTop else null
    }

    /**
     * Dismisses shell-owned overlays/dialogs/sub-screens first before delegating back navigation to active tabs.
     */
    fun handleShellLevelBack(): Boolean {
        if (_isQuickSettingsBladeOpen.value) {
            closeQuickSettingsBlade()
            return true
        }
        if (_isCompanionSearchEditing.value) {
            _isCompanionSearchEditing.value = false
            return true
        }
        if (_isSettingsTextEditing.value) {
            _isSettingsTextEditing.value = false
            return true
        }
        if (_hasInlineModalOpen.value && inlineModalDismissHandler?.invoke() == true) {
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
            if (emulatorManagerSubBackHandler?.invoke() == true) {
                return true
            }
            closeEmulatorManager()
            return true
        }
        return false
    }

    companion object {
        const val CORNER_PROMPTS_IDLE_DELAY_MS: Long = 1_000L
    }

    private data class SecondaryFlagsSlice(
        val portraitThorRigActive: Boolean,
        val secondarySleeping: Boolean,
        val releasedForLaunch: Boolean,
        val searchEditing: Boolean,
        val highlightedAndroidPackage: String?
    )

    private data class SettingsNavSlice(
        val settingsCategory: SettingsCategory,
        val settingsFocusZone: SettingsFocusZone,
        val companionSettingsCategory: CompanionSettingsCategory,
        val visFlags: PageVisibilityFlags
    )

    private data class ShellCoreSlice(
        val tab: KoreTab,
        val settingsCategory: SettingsCategory,
        val settingsFocusZone: SettingsFocusZone,
        val companionSettingsCategory: CompanionSettingsCategory,
        val showAppsPage: Boolean,
        val showCloudPage: Boolean,
        val showTrophiesPage: Boolean,
        val showDownloadsPage: Boolean,
        val highlightedAndroidPackage: String?,
        val physicalHardwareConnected: Boolean,
        val portraitThorRigActive: Boolean,
        val overlayActive: Boolean,
        val secondarySleeping: Boolean,
        val releasedForLaunch: Boolean,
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

    private data class QuickBladeSlice(
        val isOpen: Boolean,
        val hasUnread: Boolean,
        val pulseTick: Int
    )

    private data class ChromeHudSlice(
        val topBar: LandscapeTopBarState,
        val cornersVisible: Boolean,
        val overlap: CornerCursorOverlap,
        val blade: QuickBladeSlice
    )
}
