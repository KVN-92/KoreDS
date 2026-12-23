package com.example.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.di.AppContainer
import com.example.core.di.InlineCardFeedback
import com.example.core.storage.FullBackupCodec
import com.example.core.storage.KoreWorkspaceManager
import com.example.core.storage.PortableFullBackup
import com.example.core.storage.StorageMaintenanceCleaner
import com.example.core.storage.StorageMaintenanceSnapshot
import com.example.core.storage.WorkspaceStatusSnapshot
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionGameCrossRef
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.LandscapeTopBarMode
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.GitHubReleaseInfo
import com.example.data.remote.UpdateCheckState
import com.example.feature.onboarding.OnboardingAccountModal
import com.example.feature.onboarding.OnboardingEvaluator
import com.example.feature.onboarding.OnboardingSessionState
import com.example.feature.onboarding.OnboardingStep
import com.example.feature.updates.WhatsNewEvaluator
import com.example.feature.updates.WhatsNewSplashContent
import com.example.service.KoreNotificationHelper
import com.example.system.AppRefreshRate
import com.example.system.ControllerKeyCatalog
import com.example.system.ControllerTesterState
import com.example.system.HardwareTelemetryReader
import com.example.system.HardwareTelemetrySnapshot
import com.example.system.SystemPermissionState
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
import java.util.Locale

@Immutable
data class SettingsUiState(
    val settings: UserSettings = defaultUserSettings(),
    val permissionState: SystemPermissionState = SystemPermissionState(),
    val hasAllFilesAccess: Boolean = false,
    val workspaceStatus: WorkspaceStatusSnapshot = WorkspaceStatusSnapshot(),
    val hardwareTelemetry: HardwareTelemetrySnapshot = HardwareTelemetrySnapshot(),
    val controllerTesterState: ControllerTesterState = ControllerTesterState(),
    val updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    val showUpdateDialog: Boolean = false,
    val apkDownloadState: ApkUpdateDownloadState = ApkUpdateDownloadState.Idle,
    val storageMaintenance: StorageMaintenanceSnapshot = StorageMaintenanceSnapshot(),
    val removableVolumes: List<String> = emptyList(),
    val pendingFullBackupRestore: PortableFullBackup? = null,
    val inlineFeedback: Map<String, InlineCardFeedback> = emptyMap(),
    val focusedSettingRowId: String? = null,
    val activeWhatsNewSplash: WhatsNewSplashContent? = null,
    val onboardingState: OnboardingSessionState = OnboardingSessionState()
)

fun defaultUserSettings(): UserSettings = UserSettings(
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
    workspaceRootPath = "/storage/emulated/0/KoreDS",
    useCustomRomsPath = false,
    useCustomMediaPath = false,
    customMediaPath = "/storage/emulated/0/KoreDS/downloaded_media",
    swapPhysicalAbSignals = true,
    perPageThemesEnabled = true
)

/**
 * Owns persisted user settings, Permissions Hub state, live Settings Companion hardware telemetry,
 * opt-in physical Controller Tester capture, one-tap Full Backup/Restore, storage cache cleaning,
 * and in-app GitHub Pre-Release APK updates.
 */
class SettingsViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val appContext = container.appContext
    private val dao = container.dao
    private val preferences = container.preferences
    private val permissionsManager = container.permissionsManager
    private val githubUpdateClient = container.githubUpdateClient
    private val statusBus = container.statusBus

    private val backgroundJobsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val settings: StateFlow<UserSettings> = preferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = defaultUserSettings()
    )

    private val _permissionState = MutableStateFlow(permissionsManager.readPermissionState())
    val permissionState: StateFlow<SystemPermissionState> = _permissionState.asStateFlow()

    private val _hasAllFilesAccess = MutableStateFlow(container.scanner.hasAllFilesAccess())
    val hasAllFilesAccess: StateFlow<Boolean> = _hasAllFilesAccess.asStateFlow()

    private val _workspaceStatus = MutableStateFlow(WorkspaceStatusSnapshot())
    val workspaceStatus: StateFlow<WorkspaceStatusSnapshot> = _workspaceStatus.asStateFlow()

    private val _hardwareTelemetry = MutableStateFlow(HardwareTelemetrySnapshot())
    val hardwareTelemetry: StateFlow<HardwareTelemetrySnapshot> = _hardwareTelemetry.asStateFlow()

    private val _controllerTesterState = MutableStateFlow(ControllerTesterState())
    val controllerTesterState: StateFlow<ControllerTesterState> = _controllerTesterState.asStateFlow()

    private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateCheckState: StateFlow<UpdateCheckState> = _updateCheckState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _apkDownloadState = MutableStateFlow<ApkUpdateDownloadState>(ApkUpdateDownloadState.Idle)
    val apkDownloadState: StateFlow<ApkUpdateDownloadState> = _apkDownloadState.asStateFlow()

    private val _storageMaintenance = MutableStateFlow(StorageMaintenanceSnapshot())
    val storageMaintenance: StateFlow<StorageMaintenanceSnapshot> = _storageMaintenance.asStateFlow()

    private val _removableVolumes = MutableStateFlow<List<String>>(emptyList())
    val removableVolumes: StateFlow<List<String>> = _removableVolumes.asStateFlow()

    private val _pendingFullBackupRestore = MutableStateFlow<PortableFullBackup?>(null)
    val pendingFullBackupRestore: StateFlow<PortableFullBackup?> = _pendingFullBackupRestore.asStateFlow()

    private val _focusedSettingRowId = MutableStateFlow<String?>(null)
    val focusedSettingRowId: StateFlow<String?> = _focusedSettingRowId.asStateFlow()

    private val _activeWhatsNewSplash = MutableStateFlow<WhatsNewSplashContent?>(null)
    val activeWhatsNewSplash: StateFlow<WhatsNewSplashContent?> = _activeWhatsNewSplash.asStateFlow()

    private val _onboardingState = MutableStateFlow(OnboardingSessionState())
    val onboardingState: StateFlow<OnboardingSessionState> = _onboardingState.asStateFlow()

    private var apkDownloadJob: Job? = null

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(settings, _permissionState, _hasAllFilesAccess, _workspaceStatus) { s, perms, allFiles, ws ->
            SettingsCoreSlice(s, perms, allFiles, ws)
        },
        combine(_hardwareTelemetry, _controllerTesterState, _focusedSettingRowId) { tel, pad, focusedRow ->
            SettingsCompanionSlice(tel, pad, focusedRow)
        },
        combine(
            _updateCheckState,
            _showUpdateDialog,
            _apkDownloadState,
            _activeWhatsNewSplash,
            _onboardingState
        ) { check, dialog, dl, whatsNew, onboarding ->
            SettingsUpdateSlice(check, dialog, dl, whatsNew, onboarding)
        },
        combine(_storageMaintenance, _removableVolumes, _pendingFullBackupRestore) { maint, vols, pendingRestore ->
            SettingsMaintenanceSlice(maint, vols, pendingRestore)
        },
        statusBus.inlineFeedback
    ) { core, companion, update, maint, inlineMap ->
        SettingsUiState(
            settings = core.settings,
            permissionState = core.permissionState,
            hasAllFilesAccess = core.hasAllFilesAccess,
            workspaceStatus = core.workspaceStatus,
            hardwareTelemetry = companion.telemetry,
            controllerTesterState = companion.controllerTester,
            updateCheckState = update.checkState,
            showUpdateDialog = update.showDialog,
            apkDownloadState = update.downloadState,
            storageMaintenance = maint.snapshot,
            removableVolumes = maint.removableVolumes,
            pendingFullBackupRestore = maint.pendingRestore,
            inlineFeedback = inlineMap,
            focusedSettingRowId = companion.focusedRowId,
            activeWhatsNewSplash = update.whatsNewSplash,
            onboardingState = update.onboardingState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SettingsUiState(
            permissionState = _permissionState.value,
            hasAllFilesAccess = _hasAllFilesAccess.value,
            workspaceStatus = _workspaceStatus.value
        )
    )

    init {
        viewModelScope.launch {
            val currentSettings = preferences.settingsFlow.first()
            val hasGames = runCatching { dao.getAllGamesOnce().isNotEmpty() }.getOrDefault(false)
            val shouldOnboard = OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = currentSettings.onboardingCompleted,
                lastSeenVersionCode = currentSettings.lastSeenVersionCode,
                lastSeenVersionName = currentSettings.lastSeenVersionName,
                hasConfiguredAccounts = currentSettings.isRommConfigured || currentSettings.isRaConfigured,
                hasExistingGames = hasGames
            )
            if (shouldOnboard) {
                _onboardingState.value = OnboardingSessionState(
                    isActive = true,
                    isRerunFromSettings = false,
                    currentStep = OnboardingStep.WELCOME,
                    highestStepReached = 0
                )
                // Suppress What's New splash on fresh installs so users never see two popups back-to-back
                preferences.markVersionSeen(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
            } else {
                if (currentSettings.onboardingCompleted == null) {
                    preferences.setOnboardingCompleted(true)
                }
                evaluatePostUpdateWhatsNew(currentSettings)
            }
            refreshPermissions()
            refreshWorkspaceStatus(currentSettings)
            refreshStorageMaintenance(currentSettings)
            if (currentSettings.autoCheckUpdates && currentSettings.isGitHubUpdatesConfigured) {
                checkForGitHubUpdates(
                    manual = false,
                    explicitRepo = com.example.data.local.DEFAULT_GITHUB_REPO,
                    explicitToken = "",
                    explicitIncludePre = currentSettings.includePreReleases
                )
            }
        }
    }

    fun openOnboardingWizard(isRerunFromSettings: Boolean = true) {
        _onboardingState.value = OnboardingSessionState(
            isActive = true,
            isRerunFromSettings = isRerunFromSettings,
            currentStep = OnboardingStep.WELCOME,
            highestStepReached = if (isRerunFromSettings) OnboardingStep.entries.lastIndex else 0
        )
    }

    fun setOnboardingStep(step: OnboardingStep) {
        val current = _onboardingState.value
        if (!current.isActive) return
        _onboardingState.value = current.copy(
            currentStep = step,
            highestStepReached = maxOf(current.highestStepReached, step.index),
            focusedItemId = null,
            activeAccountModal = OnboardingAccountModal.NONE,
            showSkipConfirmDialog = false
        )
    }

    fun stepOnboarding(delta: Int): Boolean {
        val current = _onboardingState.value
        if (!current.isActive) return true
        val nextIndex = current.currentStep.index + delta
        if (nextIndex !in 0..OnboardingStep.entries.lastIndex) return true
        val nextStep = OnboardingStep.fromIndex(nextIndex)
        setOnboardingStep(nextStep)
        return false
    }

    fun setOnboardingFocusedItem(itemId: String?) {
        val current = _onboardingState.value
        if (current.focusedItemId != itemId) {
            _onboardingState.value = current.copy(focusedItemId = itemId)
        }
    }

    fun setOnboardingShowSkipConfirm(show: Boolean) {
        _onboardingState.value = _onboardingState.value.copy(showSkipConfirmDialog = show)
    }

    fun setOnboardingAccountModal(modal: OnboardingAccountModal) {
        _onboardingState.value = _onboardingState.value.copy(activeAccountModal = modal)
    }

    fun toggleOnboardingMorePermissions() {
        val current = _onboardingState.value
        _onboardingState.value = current.copy(showMorePermissions = !current.showMorePermissions)
    }

    fun completeOnboarding(onCompleteScan: () -> Unit = {}) {
        _onboardingState.value = OnboardingSessionState(isActive = false)
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
        }
        onCompleteScan()
    }

    fun exitOnboardingBackToSettings() {
        _onboardingState.value = OnboardingSessionState(isActive = false)
    }

    private suspend fun evaluatePostUpdateWhatsNew(currentSettings: UserSettings) {
        val installedCode = BuildConfig.VERSION_CODE
        val installedName = BuildConfig.VERSION_NAME
        val shouldShow = WhatsNewEvaluator.shouldShowSplash(
            installedVersionCode = installedCode,
            installedVersionName = installedName,
            lastSeenVersionCode = currentSettings.lastSeenVersionCode,
            lastSeenVersionName = currentSettings.lastSeenVersionName,
            pendingWhatsNewTag = currentSettings.pendingWhatsNewTag
        )
        if (shouldShow) {
            _activeWhatsNewSplash.value = WhatsNewEvaluator.resolveSplashContent(
                installedVersionName = installedName,
                pendingTag = currentSettings.pendingWhatsNewTag,
                pendingTitle = currentSettings.pendingWhatsNewTitle,
                pendingNotes = currentSettings.pendingWhatsNewNotes
            )
        } else if (currentSettings.lastSeenVersionCode == 0 && currentSettings.lastSeenVersionName.isBlank()) {
            preferences.markVersionSeen(installedCode, installedName)
        }
    }

    fun dismissWhatsNewSplash() {
        _activeWhatsNewSplash.value = null
        viewModelScope.launch {
            preferences.markVersionSeen(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
        }
    }

    fun cachePendingWhatsNewForRelease(release: GitHubReleaseInfo) {
        viewModelScope.launch {
            preferences.savePendingWhatsNew(
                tag = release.tagName,
                title = release.name,
                notes = release.changelogSummary
            )
        }
    }

    fun refreshPermissions() {
        val state = permissionsManager.readPermissionState()
        _permissionState.value = state
        _hasAllFilesAccess.value = state.hasAllFilesAccess
        refreshWorkspaceStatus()
    }

    fun refreshWorkspaceStatus(explicitSettings: UserSettings? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = explicitSettings ?: preferences.settingsFlow.first()
            _workspaceStatus.value = KoreWorkspaceManager.inspectStatus(
                workspaceRootPath = current.workspaceRootPath,
                effectiveRomsPath = current.effectiveRomsPath,
                effectiveMediaPath = current.effectiveMediaPath
            )
            _removableVolumes.value = KoreWorkspaceManager.detectRemovableStorageRoots()
        }
    }

    fun refreshStorageMaintenance(explicitSettings: UserSettings? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = explicitSettings ?: preferences.settingsFlow.first()
            _storageMaintenance.value = StorageMaintenanceCleaner.inspect(
                context = appContext,
                workspaceRootPath = current.workspaceRootPath
            )
            _removableVolumes.value = KoreWorkspaceManager.detectRemovableStorageRoots()
        }
    }

    fun clearImageCache() {
        viewModelScope.launch {
            val freedBytes = StorageMaintenanceCleaner.clearImageCache(appContext)
            refreshStorageMaintenance()
            val mb = freedBytes / (1024.0 * 1024.0)
            statusBus.postInline(
                "maintenance",
                "Image cache cleared (${String.format(Locale.US, "%.1f", mb)} MB freed) ✓"
            )
        }
    }

    fun clearUpdateApks() {
        viewModelScope.launch {
            val current = settings.value
            val (count, freedBytes) = StorageMaintenanceCleaner.clearUpdateApks(
                context = appContext,
                workspaceRootPath = current.workspaceRootPath
            )
            refreshStorageMaintenance()
            val mb = freedBytes / (1024.0 * 1024.0)
            statusBus.postInline(
                "maintenance",
                if (count > 0) {
                    "Deleted $count update APK(s) (${String.format(Locale.US, "%.1f", mb)} MB freed) ✓"
                } else {
                    "No old update APKs to clean ✓"
                }
            )
        }
    }

    fun exportFullBackup() {
        viewModelScope.launch {
            val current = preferences.settingsFlow.first()
            val consoleOverrides = dao.getAllConsoleOverridesOnce()
            val games = dao.getAllGamesOnce()
            val collections = dao.getAllCollectionsOnce()
            val refs = dao.getAllCollectionGameRefsOnce()
            val companionProfiles = dao.getAllCompanionProfilesOnce()
            FullBackupCodec.exportToWorkspace(
                workspaceRootPath = current.workspaceRootPath,
                settings = current,
                consoleOverrides = consoleOverrides,
                games = games,
                collections = collections,
                collectionRefs = refs,
                companionProfiles = companionProfiles
            ).onSuccess { file ->
                statusBus.postInline(
                    "backup",
                    "Exported backup (${games.count { it.isFavorite }} favs, ${collections.size} collections, ${companionProfiles.size} companion layouts) to ${file.name} ✓"
                )
            }.onFailure { err ->
                statusBus.postInline(
                    "backup",
                    "Could not export koreds_backup.json: ${err.localizedMessage}",
                    isError = true
                )
            }
        }
    }

    fun prepareFullBackupRestore() {
        viewModelScope.launch {
            val current = preferences.settingsFlow.first()
            FullBackupCodec.importFromWorkspace(current.workspaceRootPath)
                .onSuccess { parsed ->
                    _pendingFullBackupRestore.value = parsed
                }
                .onFailure { err ->
                    statusBus.postInline(
                        "backup",
                        "Could not read koreds_backup.json: ${err.localizedMessage}",
                        isError = true
                    )
                }
        }
    }

    fun cancelFullBackupRestore() {
        _pendingFullBackupRestore.value = null
    }

    fun confirmFullBackupRestore(onRestored: () -> Unit = {}) {
        val backup = _pendingFullBackupRestore.value ?: return
        _pendingFullBackupRestore.value = null
        viewModelScope.launch {
            val s = backup.settings
            preferences.applyRestoredNonSecretSettings(
                displayMode = runCatching { DisplayMode.valueOf(s.displayMode) }.getOrDefault(DisplayMode.AUTO),
                swapScreens = s.swapPrimaryAndSecondaryScreens,
                appRefreshRate = runCatching { AppRefreshRate.valueOf(s.appRefreshRate) }.getOrDefault(AppRefreshRate.HZ_60),
                gridDensity = runCatching { GridDensity.valueOf(s.gridDensity) }.getOrDefault(GridDensity.COZY),
                buttonLayout = runCatching { FaceButtonLayout.valueOf(s.buttonLayout) }.getOrDefault(FaceButtonLayout.NINTENDO),
                focusHaptics = s.focusHapticsEnabled,
                persistentOverlay = s.persistentSecondaryOverlay,
                autoGamingDnd = s.autoGamingDnd,
                showCompanionTicker = s.showCompanionTicker,
                hideEmptyConsoles = s.hideEmptyConsoles,
                showHiddenGames = s.showHiddenGames,
                companionOledDimSeconds = s.companionOledDimSeconds,
                analogDeadzone = s.analogDeadzone,
                smoothRepeatScroll = s.smoothRepeatScroll,
                uiSoundsEnabled = s.uiSoundsEnabled,
                landscapeTopBarMode = runCatching {
                    LandscapeTopBarMode.valueOf(s.landscapeTopBarMode)
                }.getOrDefault(LandscapeTopBarMode.AUTO),
                immersiveMode = s.immersiveMode,
                swapPhysicalAbSignals = s.swapPhysicalAbSignals,
                showAppsPage = s.showAppsPage,
                showCloudPage = s.showCloudPage,
                showTrophiesPage = s.showTrophiesPage,
                showDownloadsPage = s.showDownloadsPage,
                hiddenAndroidPackages = s.hiddenAndroidPackages.toSet(),
                walkthroughSearchEngine = s.walkthroughSearchEngine,
                companionRaAutoRefresh = s.companionRaAutoRefresh,
                speedrunShowCentiseconds = s.speedrunShowCentiseconds,
                speedrunSplitHaptics = s.speedrunSplitHaptics,
                workspaceRootPath = s.workspaceRootPath,
                useCustomRomsPath = s.useCustomRomsPath,
                customRomsPath = s.customRomsPath,
                useCustomMediaPath = s.useCustomMediaPath,
                customMediaPath = s.customMediaPath,
                useSecondaryRomsPath = s.useSecondaryRomsPath,
                secondaryRomsPath = s.secondaryRomsPath,
                homeHubConfigJson = s.homeHubConfigJson,
                dualScreenBrightnessSplit = s.dualScreenBrightnessSplit,
                topScreenBrightness = s.topScreenBrightness,
                bottomScreenBrightness = s.bottomScreenBrightness,
                consoleBackdropStyle = runCatching {
                    com.example.data.local.ConsoleBackdropStyle.valueOf(s.consoleBackdropStyle)
                }.getOrDefault(com.example.data.local.ConsoleBackdropStyle.SILK_WAVES),
                consoleSoundPack = runCatching {
                    com.example.data.local.ConsoleSoundPack.valueOf(s.consoleSoundPack)
                }.getOrDefault(com.example.data.local.ConsoleSoundPack.TACTILE_CONSOLE)
            )

            backup.consoleOverrides.forEach { rule ->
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
            }

            // Re-pin backed-up Android apps that are currently installed on the device
            val installedByPkg = container.scanner.queryLaunchableInstalledApps()
                .associateBy { it.packageName }
            val desiredPinnedPackages = (
                backup.pinnedAndroidPackages +
                    backup.games.filter { it.consoleSlug == "android" }.map { it.fileName }
                ).map { it.trim() }.filter { it.isNotBlank() }.distinct()
            desiredPinnedPackages.forEach { pkg ->
                val installedApp = installedByPkg[pkg] ?: return@forEach
                container.scanner.setAndroidGameIncluded(installedApp, included = true)
            }

            val existingGames = dao.getAllGamesOnce()
            val byKey = existingGames.associateBy {
                FullBackupCodec.gamePortableKey(it.consoleSlug, it.fileName)
            }

            var matchedGames = 0
            val updatedGames = mutableListOf<com.example.data.local.GameEntity>()
            backup.games.forEach { rec ->
                val key = FullBackupCodec.gamePortableKey(rec.consoleSlug, rec.fileName)
                val target = byKey[key] ?: return@forEach
                matchedGames++
                updatedGames.add(
                    target.copy(
                        customTitle = rec.customTitle?.takeIf { it.isNotBlank() },
                        isFavorite = rec.isFavorite,
                        isHidden = rec.isHidden,
                        totalPlayTimeMs = maxOf(target.totalPlayTimeMs, rec.totalPlayTimeMs),
                        launchCount = maxOf(target.launchCount, rec.launchCount),
                        lastPlayedAt = listOfNotNull(target.lastPlayedAt, rec.lastPlayedAt).maxOrNull(),
                        secondScreenMode = rec.secondScreenMode,
                        romMd5Hash = rec.romMd5Hash ?: target.romMd5Hash,
                        raGameId = rec.raGameId ?: target.raGameId,
                        emulatorOverridePackage = rec.emulatorOverridePackage,
                        emulatorOverridePresetId = rec.emulatorOverridePresetId,
                        emulatorOverrideCoreName = rec.emulatorOverrideCoreName,
                        emulatorOverrideRetroArchPackage = rec.emulatorOverrideRetroArchPackage
                    )
                )
            }
            if (updatedGames.isNotEmpty()) {
                updatedGames.chunked(500).forEach { dao.upsertGames(it) }
            }

            backup.collections.forEach { coll ->
                dao.upsertCollection(
                    CollectionEntity(
                        id = coll.id,
                        name = coll.name,
                        accentColorHex = coll.accentColorHex,
                        createdAt = coll.createdAt
                    )
                )
                coll.gameKeys.forEach { key ->
                    val target = byKey[key] ?: return@forEach
                    dao.upsertCollectionGameRef(
                        CollectionGameCrossRef(collectionId = coll.id, gameId = target.id)
                    )
                }
            }

            backup.companionProfiles.forEach { prof ->
                val target = byKey[prof.gameKey] ?: return@forEach
                dao.upsertCompanionProfile(
                    com.example.data.local.GameCompanionProfileEntity(
                        gameId = target.id,
                        enabledWidgetsCsv = prof.enabledWidgetsCsv,
                        notesText = prof.notesText,
                        checklistJson = prof.checklistJson,
                        pinnedAchievementIdsCsv = prof.pinnedAchievementIdsCsv,
                        pinnedAppPackagesCsv = prof.pinnedAppPackagesCsv,
                        speedrunSplitsJson = prof.speedrunSplitsJson,
                        speedrunPbMs = prof.speedrunPbMs,
                        speedrunAttempts = prof.speedrunAttempts,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }

            refreshWorkspaceStatus()
            onRestored()
            statusBus.postInline(
                "backup",
                "Restored ${backup.consoleOverrides.size} console rule(s), $matchedGames game(s), ${backup.collections.size} collection(s), ${backup.companionProfiles.size} companion layout(s) ✓"
            )
        }
    }

    fun restoreGamingDndOnResume(): Boolean = permissionsManager.restoreGamingDnd()

    fun refreshHardwareTelemetry() {
        val current = settings.value
        viewModelScope.launch(Dispatchers.IO) {
            _hardwareTelemetry.value = HardwareTelemetryReader.readSnapshot(
                appContext,
                current.effectiveRomsPath
            )
            _workspaceStatus.value = KoreWorkspaceManager.inspectStatus(
                workspaceRootPath = current.workspaceRootPath,
                effectiveRomsPath = current.effectiveRomsPath,
                effectiveMediaPath = current.effectiveMediaPath
            )
        }
    }

    fun setFocusedSettingRowId(rowId: String?) {
        if (_focusedSettingRowId.value != rowId) {
            _focusedSettingRowId.value = rowId
        }
    }

    fun setControllerTestCapturing(enabled: Boolean) {
        val current = _controllerTesterState.value
        _controllerTesterState.value = current.copy(
            isCapturing = enabled,
            pressedKeyCodes = emptySet(),
            leftStickX = 0f,
            leftStickY = 0f,
            rightStickX = 0f,
            rightStickY = 0f
        )
    }

    fun onControllerTestKeyEvent(keyCode: Int, isDown: Boolean) {
        val current = _controllerTesterState.value
        if (!current.isCapturing) return
        val layout = settings.value.buttonLayout
        val nextPressed = if (isDown) {
            current.pressedKeyCodes + keyCode
        } else {
            current.pressedKeyCodes - keyCode
        }
        val label = if (isDown) {
            ControllerKeyCatalog.labelForKey(keyCode, layout)
        } else {
            current.lastButtonLabel
        }
        _controllerTesterState.value = current.copy(
            pressedKeyCodes = nextPressed,
            lastButtonLabel = label,
            totalPressCount = if (isDown) current.totalPressCount + 1 else current.totalPressCount
        )
    }

    fun onControllerTestStickAxes(
        leftX: Float,
        leftY: Float,
        rightX: Float,
        rightY: Float
    ) {
        val current = _controllerTesterState.value
        if (!current.isCapturing) return
        val clampedLX = leftX.coerceIn(-1f, 1f)
        val clampedLY = leftY.coerceIn(-1f, 1f)
        val clampedRX = rightX.coerceIn(-1f, 1f)
        val clampedRY = rightY.coerceIn(-1f, 1f)
        val movedLeft = kotlin.math.hypot(clampedLX.toDouble(), clampedLY.toDouble()) > 0.22
        val movedRight = kotlin.math.hypot(clampedRX.toDouble(), clampedRY.toDouble()) > 0.22
        val stickLabel = when {
            movedLeft -> "Left Stick"
            movedRight -> "Right Stick"
            else -> current.lastButtonLabel
        }
        _controllerTesterState.value = current.copy(
            leftStickX = clampedLX,
            leftStickY = clampedLY,
            rightStickX = clampedRX,
            rightStickY = clampedRY,
            lastButtonLabel = stickLabel
        )
    }

    fun setDisplayMode(mode: DisplayMode) {
        viewModelScope.launch { preferences.setDisplayMode(mode) }
    }

    fun setSwapPrimaryAndSecondaryScreens(enabled: Boolean) {
        viewModelScope.launch { preferences.setSwapPrimaryAndSecondaryScreens(enabled) }
    }

    fun setAppRefreshRate(rate: AppRefreshRate) {
        viewModelScope.launch { preferences.setAppRefreshRate(rate) }
    }

    fun setButtonLayout(layout: FaceButtonLayout) {
        viewModelScope.launch { preferences.setButtonLayout(layout) }
    }

    fun setPerPageThemesEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setPerPageThemesEnabled(enabled) }
    }

    fun setFocusHaptics(enabled: Boolean) {
        viewModelScope.launch { preferences.setFocusHaptics(enabled) }
    }

    fun setGridDensity(density: GridDensity) {
        viewModelScope.launch { preferences.setGridDensity(density) }
    }

    fun setPersistentSecondaryOverlay(enabled: Boolean) {
        viewModelScope.launch { preferences.setPersistentSecondaryOverlay(enabled) }
    }

    fun setAutoGamingDnd(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoGamingDnd(enabled) }
    }

    fun setShowCompanionTicker(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowCompanionTicker(enabled) }
    }

    fun setHideEmptyConsoles(enabled: Boolean) {
        viewModelScope.launch { preferences.setHideEmptyConsoles(enabled) }
    }

    fun setShowHiddenGames(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowHiddenGames(enabled) }
    }

    fun setCompanionOledDimSeconds(seconds: Int) {
        viewModelScope.launch { preferences.setCompanionOledDimSeconds(seconds) }
    }

    fun setAnalogDeadzone(deadzone: Float) {
        viewModelScope.launch { preferences.setAnalogDeadzone(deadzone) }
    }

    fun setSmoothRepeatScroll(enabled: Boolean) {
        viewModelScope.launch { preferences.setSmoothRepeatScroll(enabled) }
    }

    fun setUiSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setUiSoundsEnabled(enabled) }
    }

    fun setLandscapeTopBarMode(mode: LandscapeTopBarMode) {
        viewModelScope.launch { preferences.setLandscapeTopBarMode(mode) }
    }

    fun setImmersiveMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setImmersiveMode(enabled) }
    }

    fun setSwapPhysicalAbSignals(enabled: Boolean) {
        viewModelScope.launch { preferences.setSwapPhysicalAbSignals(enabled) }
    }

    fun setShowAppsPage(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowAppsPage(enabled) }
    }

    fun setShowCloudPage(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowCloudPage(enabled) }
    }

    fun setShowTrophiesPage(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowTrophiesPage(enabled) }
    }

    fun setShowDownloadsPage(enabled: Boolean) {
        viewModelScope.launch { preferences.setShowDownloadsPage(enabled) }
    }

    fun setAndroidPackageHidden(packageName: String, hidden: Boolean) {
        viewModelScope.launch { preferences.setAndroidPackageHidden(packageName, hidden) }
    }

    fun setWalkthroughSearchEngine(engineId: String) {
        viewModelScope.launch { preferences.setWalkthroughSearchEngine(engineId) }
    }

    fun setCompanionRaAutoRefresh(enabled: Boolean) {
        viewModelScope.launch { preferences.setCompanionRaAutoRefresh(enabled) }
    }

    fun setSpeedrunShowCentiseconds(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpeedrunShowCentiseconds(enabled) }
    }

    fun setSpeedrunSplitHaptics(enabled: Boolean) {
        viewModelScope.launch { preferences.setSpeedrunSplitHaptics(enabled) }
    }

    fun setOsThemeAccent(accent: com.example.data.local.OsThemeAccent) {
        viewModelScope.launch { preferences.setOsThemeAccent(accent) }
    }

    fun setAtmosphericBackdropEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setAtmosphericBackdropEnabled(enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { preferences.setReduceMotion(enabled) }
    }

    fun setConsoleBackdropStyle(style: com.example.data.local.ConsoleBackdropStyle) {
        viewModelScope.launch { preferences.setConsoleBackdropStyle(style) }
    }

    fun setConsoleSoundPack(pack: com.example.data.local.ConsoleSoundPack) {
        com.example.util.UiSoundEngine.setActiveSoundPack(pack)
        viewModelScope.launch { preferences.setConsoleSoundPack(pack) }
    }

    fun setDualScreenBrightnessSplit(enabled: Boolean, syncSeedLevel: Int? = null) {
        viewModelScope.launch {
            preferences.setDualScreenBrightnessSplit(enabled, syncSeedLevel)
        }
    }

    fun setTopScreenBrightness(level: Int) {
        viewModelScope.launch {
            preferences.setTopScreenBrightness(level)
        }
    }

    fun setBottomScreenBrightness(level: Int) {
        viewModelScope.launch {
            preferences.setBottomScreenBrightness(level)
        }
    }

    fun isSafeGitHubUrl(url: String): Boolean = githubUpdateClient.isSafeGitHubUrl(url)

    fun openUpdateDialog() {
        _showUpdateDialog.value = true
    }

    fun closeUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun dismissUpdateForTag(tag: String) {
        _showUpdateDialog.value = false
        cancelApkUpdateDownload()
        viewModelScope.launch {
            preferences.setDismissedUpdateTag(tag)
        }
    }

    fun downloadApkUpdate(release: GitHubReleaseInfo) {
        if (_apkDownloadState.value is ApkUpdateDownloadState.Downloading) return
        val current = settings.value
        val token = current.githubToken
        val updatesDir = KoreWorkspaceManager.resolveUpdatesDirectory(
            workspaceRootPath = current.workspaceRootPath,
            fallbackCacheDir = appContext.cacheDir
        )
        val fileName = githubUpdateClient.sanitizeApkFileName(
            release.apkAssetName ?: "KoreDS-${release.tagName}.apk"
        )

        apkDownloadJob?.cancel()
        apkDownloadJob = backgroundJobsScope.launch {
            _apkDownloadState.value = ApkUpdateDownloadState.Downloading(
                tagName = release.tagName,
                fileName = fileName,
                downloadedBytes = 0L,
                totalBytes = release.apkAssetSizeBytes
            )
            val result = githubUpdateClient.downloadReleaseApk(
                release = release,
                githubToken = token,
                updatesCacheDir = updatesDir
            ) { downloaded, total ->
                _apkDownloadState.value = ApkUpdateDownloadState.Downloading(
                    tagName = release.tagName,
                    fileName = fileName,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }
            result.onSuccess { apkFile ->
                preferences.savePendingWhatsNew(
                    tag = release.tagName,
                    title = release.name,
                    notes = release.changelogSummary
                )
                _apkDownloadState.value = ApkUpdateDownloadState.ReadyToInstall(
                    tagName = release.tagName,
                    fileName = apkFile.name,
                    apkFilePath = apkFile.absolutePath
                )
                refreshStorageMaintenance()
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to download update APK."
                _apkDownloadState.value = ApkUpdateDownloadState.Error(message)
                statusBus.postInline("updates", message, isError = true)
            }
        }
    }

    fun cancelApkUpdateDownload() {
        apkDownloadJob?.cancel()
        apkDownloadJob = null
        if (_apkDownloadState.value is ApkUpdateDownloadState.Downloading) {
            _apkDownloadState.value = ApkUpdateDownloadState.Idle
        }
    }

    fun resetApkDownloadState() {
        apkDownloadJob?.cancel()
        apkDownloadJob = null
        _apkDownloadState.value = ApkUpdateDownloadState.Idle
    }

    fun setIncludePreReleases(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setIncludePreReleases(enabled)
            val s = settings.value
            if (s.isGitHubUpdatesConfigured) {
                checkForGitHubUpdates(
                    manual = false,
                    explicitRepo = s.githubRepo,
                    explicitToken = s.githubToken,
                    explicitIncludePre = enabled
                )
            }
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoCheckUpdates(enabled) }
    }

    fun scanForGitHubUpdatesManually() {
        viewModelScope.launch {
            val s = settings.value
            preferences.setDismissedUpdateTag("")
            checkForGitHubUpdates(
                manual = true,
                explicitRepo = com.example.data.local.DEFAULT_GITHUB_REPO,
                explicitToken = "",
                explicitIncludePre = s.includePreReleases,
                openDialogOnManualMatch = false
            )
        }
    }

    fun checkForGitHubUpdates(
        manual: Boolean = true,
        explicitRepo: String? = null,
        explicitToken: String? = null,
        explicitIncludePre: Boolean? = null,
        openDialogOnManualMatch: Boolean = false
    ) {
        viewModelScope.launch {
            val s = settings.value
            val repo = (explicitRepo ?: s.githubRepo).trim().ifBlank { com.example.data.local.DEFAULT_GITHUB_REPO }
            val token = (explicitToken ?: s.githubToken).trim()
            val includePre = explicitIncludePre ?: s.includePreReleases

            _updateCheckState.value = UpdateCheckState.Checking
            githubUpdateClient.fetchLatestRelease(
                rawRepoInput = repo,
                githubToken = token,
                includePreReleases = includePre
            ).onSuccess { release ->
                if (release == null) {
                    val msg = if (includePre) {
                        "No GitHub releases published yet."
                    } else {
                        "No stable releases found (enable Pre-Releases to see test builds)."
                    }
                    _updateCheckState.value = UpdateCheckState.UpToDate(BuildConfig.VERSION_NAME)
                    if (manual) statusBus.postInline("updates", msg)
                    return@onSuccess
                }

                val newer = githubUpdateClient.isReleaseNewer(
                    remoteTag = release.tagName,
                    installedVersionName = BuildConfig.VERSION_NAME
                )
                if (newer) {
                    val currentDl = _apkDownloadState.value
                    if (currentDl is ApkUpdateDownloadState.ReadyToInstall && currentDl.tagName != release.tagName) {
                        _apkDownloadState.value = ApkUpdateDownloadState.Idle
                    }
                    _updateCheckState.value = UpdateCheckState.UpdateAvailable(release)
                    KoreNotificationHelper.postUpdateAvailableNotification(
                        context = appContext,
                        versionTitle = release.name,
                        tagName = release.tagName,
                        isPreRelease = release.isPreRelease
                    )
                    if (manual && openDialogOnManualMatch) {
                        _showUpdateDialog.value = true
                    } else if (manual) {
                        statusBus.postInline("updates", "Update ${release.tagName} found — press Download to fetch APK.")
                    }
                } else {
                    _updateCheckState.value = UpdateCheckState.UpToDate(release.tagName)
                    if (manual) {
                        statusBus.postInline(
                            "updates",
                            "KoreDS v${BuildConfig.VERSION_NAME} is up to date (${release.tagName}) ✓"
                        )
                    }
                }
            }.onFailure { err ->
                val message = err.localizedMessage ?: "Failed to reach GitHub Releases."
                _updateCheckState.value = UpdateCheckState.Error(message)
                if (manual) statusBus.postInline("updates", message, isError = true)
            }
        }
    }

    fun clearSavedCredentials(onClearedSessions: () -> Unit) {
        viewModelScope.launch {
            preferences.clearAllCredentials()
            onClearedSessions()
            _updateCheckState.value = UpdateCheckState.Idle
            resetApkDownloadState()
            statusBus.postInline("about", "Cleared saved RomM, RetroAchievements & GitHub tokens ✓")
        }
    }

    private data class SettingsCoreSlice(
        val settings: UserSettings,
        val permissionState: SystemPermissionState,
        val hasAllFilesAccess: Boolean,
        val workspaceStatus: WorkspaceStatusSnapshot
    )

    private data class SettingsCompanionSlice(
        val telemetry: HardwareTelemetrySnapshot,
        val controllerTester: ControllerTesterState,
        val focusedRowId: String?
    )

    private data class SettingsUpdateSlice(
        val checkState: UpdateCheckState,
        val showDialog: Boolean,
        val downloadState: ApkUpdateDownloadState,
        val whatsNewSplash: WhatsNewSplashContent?,
        val onboardingState: OnboardingSessionState
    )

    private data class SettingsMaintenanceSlice(
        val snapshot: StorageMaintenanceSnapshot,
        val removableVolumes: List<String>,
        val pendingRestore: PortableFullBackup?
    )
}
