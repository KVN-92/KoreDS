package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import com.example.ui.components.KoreAlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.LandscapeTopBarMode
import com.example.data.local.RommAuthMode
import com.example.data.remote.ScrapeProgress
import com.example.feature.shell.SettingsCategory
import com.example.system.AppRefreshRate
import com.example.system.RefreshRateController
import com.example.system.SystemPermissionsManager
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.PermissionsHubCard
import java.io.File

private enum class FolderPickTarget {
    WORKSPACE_ROOT,
    CUSTOM_ROMS,
    CUSTOM_MEDIA,
    SECONDARY_ROMS
}

/**
 * 5-tab L2/R2-switchable Settings screen (General, Controller, Emulators, Storage & Backup, Accounts).
 * Eliminates 40+ D-pad clicks while preserving General as the default first tab with Display & Dual-Screen
 * and the single-source-of-truth Permissions Hub.
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    modifier: Modifier = Modifier,
    activeCategory: SettingsCategory = SettingsCategory.GENERAL,
    isDualScreenModeActive: Boolean,
    permissionsManager: SystemPermissionsManager,
    scrapeProgress: ScrapeProgress,
    adaptiveLayout: KoreAdaptiveLayout,
    onSelectCategory: (SettingsCategory) -> Unit = {},
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetSwapPrimaryAndSecondaryScreens: (Boolean) -> Unit,
    onSetAppRefreshRate: (AppRefreshRate) -> Unit,
    onSetGridDensity: (GridDensity) -> Unit,
    onSetLandscapeTopBarMode: (LandscapeTopBarMode) -> Unit = {},
    onSetHideEmptyConsoles: (Boolean) -> Unit = {},
    onSetShowHiddenGames: (Boolean) -> Unit = {},
    onSetCompanionOledDimSeconds: (Int) -> Unit = {},
    onSetButtonLayout: (FaceButtonLayout) -> Unit,
    onSetFocusHaptics: (Boolean) -> Unit,
    onSetUiSoundsEnabled: (Boolean) -> Unit = {},
    onSetSmoothRepeatScroll: (Boolean) -> Unit = {},
    onSetAnalogDeadzone: (Float) -> Unit = {},
    onSetPersistentSecondaryOverlay: (Boolean) -> Unit,
    onSetAutoGamingDnd: (Boolean) -> Unit,
    onSetShowCompanionTicker: (Boolean) -> Unit,
    onSaveWorkspaceAndScan: (
        workspaceRootPath: String,
        useCustomRoms: Boolean,
        customRomsPath: String,
        useCustomMedia: Boolean,
        customMediaPath: String,
        useSecondaryRoms: Boolean,
        secondaryRomsPath: String
    ) -> Unit,
    onCreateFullWorkspace: (
        workspaceRootPath: String,
        useCustomRoms: Boolean,
        customRomsPath: String,
        useCustomMedia: Boolean,
        customMediaPath: String
    ) -> Unit,
    onCreateEsdeRomFolders: (effectiveRomsPath: String) -> Unit,
    onCreateEsdeMediaFolders: (effectiveMediaPath: String) -> Unit,
    onScrapeMissing: () -> Unit,
    onRescrapeAll: () -> Unit,
    onCancelScrape: () -> Unit = {},
    onExportFullBackup: () -> Unit = {},
    onPrepareFullBackupRestore: () -> Unit = {},
    onConfirmFullBackupRestore: () -> Unit = {},
    onCancelFullBackupRestore: () -> Unit = {},
    onExportEmulatorConfig: () -> Unit = {},
    onImportEmulatorConfig: () -> Unit = {},
    onClearImageCache: () -> Unit = {},
    onClearUpdateApks: () -> Unit = {},
    onConnectRomm: (String, RommAuthMode, String, String, String) -> Unit,
    onSaveRaAccount: (String, String) -> Unit,
    onSaveGitHubAndCheckUpdates: (String, String, Boolean, Boolean) -> Unit,
    onSetIncludePreReleases: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onClearCredentials: () -> Unit,
    onRefreshStoragePermission: () -> Unit,
    onNavigateHome: () -> Unit,
    installedEmulatorCount: Int = 0,
    detectedRetroArchCoreCount: Int = 0,
    manualOverrideCount: Int = 0,
    isScanningEmulators: Boolean = false,
    onOpenEmulatorManager: () -> Unit = {},
    onRescanEmulatorsNow: () -> Unit = {}
) {
    BackHandler { onNavigateHome() }

    val context = LocalContext.current
    val settings = uiState.settings

    var workspaceRootInput by remember(settings.workspaceRootPath) {
        mutableStateOf(settings.workspaceRootPath)
    }
    var useCustomRomsInput by remember(settings.useCustomRomsPath) {
        mutableStateOf(settings.useCustomRomsPath)
    }
    var customRomsInput by remember(settings.rootRomsPath) {
        mutableStateOf(settings.rootRomsPath)
    }
    var useCustomMediaInput by remember(settings.useCustomMediaPath) {
        mutableStateOf(settings.useCustomMediaPath)
    }
    var customMediaInput by remember(settings.customMediaPath) {
        mutableStateOf(settings.customMediaPath)
    }
    var useSecondaryRomsInput by remember(settings.useSecondaryRomsPath) {
        mutableStateOf(settings.useSecondaryRomsPath)
    }
    var secondaryRomsInput by remember(settings.secondaryRomsPath) {
        mutableStateOf(settings.secondaryRomsPath)
    }
    var pendingPickTarget by remember { mutableStateOf(FolderPickTarget.WORKSPACE_ROOT) }

    var rommUrlInput by remember(settings.rommBaseUrl) { mutableStateOf(settings.rommBaseUrl) }
    var rommAuthMode by remember(settings.rommAuthMode) { mutableStateOf(settings.rommAuthMode) }
    var rommUsernameInput by remember(settings.rommUsername) { mutableStateOf(settings.rommUsername) }
    var rommPasswordInput by remember { mutableStateOf("") }
    var rommApiTokenInput by remember(settings.rommApiToken) {
        mutableStateOf(settings.rommApiToken.removePrefix("Bearer ").trim())
    }
    var raUsernameInput by remember(settings.raUsername) { mutableStateOf(settings.raUsername) }
    var raApiKeyInput by remember(settings.raApiKey) { mutableStateOf(settings.raApiKey) }
    var githubRepoInput by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }
    var githubTokenInput by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }

    LaunchedEffect(
        settings.workspaceRootPath,
        settings.useCustomRomsPath,
        settings.rootRomsPath,
        settings.useCustomMediaPath,
        settings.customMediaPath,
        settings.useSecondaryRomsPath,
        settings.secondaryRomsPath
    ) {
        workspaceRootInput = settings.workspaceRootPath
        useCustomRomsInput = settings.useCustomRomsPath
        customRomsInput = settings.rootRomsPath
        useCustomMediaInput = settings.useCustomMediaPath
        customMediaInput = settings.customMediaPath
        useSecondaryRomsInput = settings.useSecondaryRomsPath
        secondaryRomsInput = settings.secondaryRomsPath
    }

    val computeEffectiveRoms: () -> String = {
        if (useCustomRomsInput && customRomsInput.isNotBlank()) {
            customRomsInput.trim()
        } else {
            File(workspaceRootInput.trim().ifBlank { "/storage/emulated/0/KoreDS" }, KoreWorkspaceManager.ROMS_DIR_NAME).path
        }
    }

    val computeEffectiveMedia: () -> String = {
        if (useCustomMediaInput && customMediaInput.isNotBlank()) {
            customMediaInput.trim()
        } else {
            File(workspaceRootInput.trim().ifBlank { "/storage/emulated/0/KoreDS" }, KoreWorkspaceManager.MEDIA_DIR_NAME).path
        }
    }

    val folderTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val resolved = resolveDirectoryPathFromTreeUri(treeUri)
            if (resolved != null) {
                when (pendingPickTarget) {
                    FolderPickTarget.WORKSPACE_ROOT -> workspaceRootInput = resolved
                    FolderPickTarget.CUSTOM_ROMS -> {
                        useCustomRomsInput = true
                        customRomsInput = resolved
                    }
                    FolderPickTarget.CUSTOM_MEDIA -> {
                        useCustomMediaInput = true
                        customMediaInput = resolved
                    }
                    FolderPickTarget.SECONDARY_ROMS -> {
                        useSecondaryRomsInput = true
                        secondaryRomsInput = resolved
                    }
                }
                onSaveWorkspaceAndScan(
                    workspaceRootInput,
                    useCustomRomsInput,
                    customRomsInput,
                    useCustomMediaInput,
                    customMediaInput,
                    useSecondaryRomsInput,
                    secondaryRomsInput
                )
            }
        }
    }

    val supportedRefreshRatesLabel = remember(context) {
        RefreshRateController.readSupportedRefreshRatesSummary(context)
    }

    val displayAndControlsCard: @Composable () -> Unit = {
        DisplayInputSettingsCard(
            settings = settings,
            isDualScreenModeActive = isDualScreenModeActive,
            supportedRefreshRatesLabel = supportedRefreshRatesLabel,
            onSetDisplayMode = onSetDisplayMode,
            onSetSwapPrimaryAndSecondaryScreens = onSetSwapPrimaryAndSecondaryScreens,
            onSetAppRefreshRate = onSetAppRefreshRate,
            onSetGridDensity = onSetGridDensity,
            onSetLandscapeTopBarMode = onSetLandscapeTopBarMode,
            onSetHideEmptyConsoles = onSetHideEmptyConsoles,
            onSetShowHiddenGames = onSetShowHiddenGames,
            onSetCompanionOledDimSeconds = onSetCompanionOledDimSeconds
        )
    }

    val permissionsHubCard: @Composable () -> Unit = {
        PermissionsHubCard(
            permissionState = uiState.permissionState,
            settings = settings,
            permissionsManager = permissionsManager,
            onRefreshPermissions = onRefreshStoragePermission,
            onSetPersistentSecondaryOverlay = onSetPersistentSecondaryOverlay,
            onSetAutoGamingDnd = onSetAutoGamingDnd,
            onSetShowCompanionTicker = onSetShowCompanionTicker,
            showDualScreenPermissions = isDualScreenModeActive
        )
    }

    val controllerAudioCard: @Composable () -> Unit = {
        ControllerAudioSettingsCard(
            settings = settings,
            onSetButtonLayout = onSetButtonLayout,
            onSetFocusHaptics = onSetFocusHaptics,
            onSetUiSoundsEnabled = onSetUiSoundsEnabled,
            onSetSmoothRepeatScroll = onSetSmoothRepeatScroll,
            onSetAnalogDeadzone = onSetAnalogDeadzone
        )
    }

    val storageCard: @Composable () -> Unit = {
        StorageSettingsCard(
            workspaceStatus = uiState.workspaceStatus,
            workspaceRootInput = workspaceRootInput,
            useCustomRomsInput = useCustomRomsInput,
            customRomsInput = customRomsInput,
            useCustomMediaInput = useCustomMediaInput,
            customMediaInput = customMediaInput,
            useSecondaryRomsInput = useSecondaryRomsInput,
            secondaryRomsInput = secondaryRomsInput,
            removableVolumes = uiState.removableVolumes,
            onWorkspaceRootChange = { workspaceRootInput = it },
            onToggleCustomRoms = { enabled ->
                useCustomRomsInput = enabled
                if (enabled && customRomsInput.isBlank()) {
                    customRomsInput = computeEffectiveRoms()
                }
            },
            onCustomRomsChange = { customRomsInput = it },
            onToggleCustomMedia = { enabled ->
                useCustomMediaInput = enabled
                if (enabled && customMediaInput.isBlank()) {
                    customMediaInput = computeEffectiveMedia()
                }
            },
            onCustomMediaChange = { customMediaInput = it },
            onToggleSecondaryRoms = { enabled ->
                useSecondaryRomsInput = enabled
                if (enabled && secondaryRomsInput.isBlank() && uiState.removableVolumes.isNotEmpty()) {
                    secondaryRomsInput = File(uiState.removableVolumes.first(), "ROMs").path
                }
            },
            onSecondaryRomsChange = { secondaryRomsInput = it },
            onBrowseWorkspaceRoot = {
                pendingPickTarget = FolderPickTarget.WORKSPACE_ROOT
                folderTreeLauncher.launch(null)
            },
            onBrowseCustomRoms = {
                pendingPickTarget = FolderPickTarget.CUSTOM_ROMS
                folderTreeLauncher.launch(null)
            },
            onBrowseCustomMedia = {
                pendingPickTarget = FolderPickTarget.CUSTOM_MEDIA
                folderTreeLauncher.launch(null)
            },
            onBrowseSecondaryRoms = {
                pendingPickTarget = FolderPickTarget.SECONDARY_ROMS
                folderTreeLauncher.launch(null)
            },
            onCreateAllFolders = {
                onCreateFullWorkspace(
                    workspaceRootInput,
                    useCustomRomsInput,
                    customRomsInput,
                    useCustomMediaInput,
                    customMediaInput
                )
            },
            onCreateRomFolders = {
                onCreateEsdeRomFolders(computeEffectiveRoms())
            },
            onCreateMediaFolders = {
                onCreateEsdeMediaFolders(computeEffectiveMedia())
            },
            onSaveAndScan = {
                onSaveWorkspaceAndScan(
                    workspaceRootInput,
                    useCustomRomsInput,
                    customRomsInput,
                    useCustomMediaInput,
                    customMediaInput,
                    useSecondaryRomsInput,
                    secondaryRomsInput
                )
            }
        )
    }

    val scraperCard: @Composable () -> Unit = {
        ScraperSettingsCard(
            scrapeProgress = scrapeProgress,
            onScrapeMissing = onScrapeMissing,
            onRescrapeAll = onRescrapeAll,
            onCancelScrape = onCancelScrape
        )
    }

    val backupHubCard: @Composable () -> Unit = {
        BackupAndConfigHubCard(
            workspaceRootPath = settings.workspaceRootPath,
            onExportFullBackup = onExportFullBackup,
            onPrepareFullBackupRestore = onPrepareFullBackupRestore,
            onExportEmulatorConfig = onExportEmulatorConfig,
            onImportEmulatorConfig = onImportEmulatorConfig
        )
    }

    val maintenanceCard: @Composable () -> Unit = {
        StorageMaintenanceCard(
            snapshot = uiState.storageMaintenance,
            onClearImageCache = onClearImageCache,
            onClearUpdateApks = onClearUpdateApks
        )
    }

    val emulatorManagerCard: @Composable () -> Unit = {
        EmulatorManagerSettingsCard(
            installedEmulatorCount = installedEmulatorCount,
            detectedRetroArchCoreCount = detectedRetroArchCoreCount,
            manualOverrideCount = manualOverrideCount,
            isScanningEmulators = isScanningEmulators,
            onOpenEmulatorManager = onOpenEmulatorManager,
            onAutoScanNow = onRescanEmulatorsNow
        )
    }

    val rommCard: @Composable () -> Unit = {
        RommAccountSettingsCard(
            urlInput = rommUrlInput,
            authMode = rommAuthMode,
            usernameInput = rommUsernameInput,
            passwordInput = rommPasswordInput,
            apiTokenInput = rommApiTokenInput,
            onUrlChange = { rommUrlInput = it },
            onAuthModeChange = { rommAuthMode = it },
            onUsernameChange = { rommUsernameInput = it },
            onPasswordChange = { rommPasswordInput = it },
            onApiTokenChange = { rommApiTokenInput = it },
            onConnect = {
                onConnectRomm(
                    rommUrlInput,
                    rommAuthMode,
                    rommUsernameInput,
                    rommPasswordInput,
                    rommApiTokenInput
                )
            }
        )
    }

    val raCard: @Composable () -> Unit = {
        RetroAchievementsSettingsCard(
            usernameInput = raUsernameInput,
            apiKeyInput = raApiKeyInput,
            onUsernameChange = { raUsernameInput = it },
            onApiKeyChange = { raApiKeyInput = it },
            onSaveAccount = { onSaveRaAccount(raUsernameInput, raApiKeyInput) },
            onOpenRaSettingsUrl = {
                val browserIntent = Intent(
                    Intent.ACTION_VIEW,
                    "https://retroachievements.org/settings".toUri()
                )
                runCatching { context.startActivity(browserIntent) }
            },
            onClearAllCredentials = {
                rommPasswordInput = ""
                rommApiTokenInput = ""
                raApiKeyInput = ""
                githubTokenInput = ""
                onClearCredentials()
            }
        )
    }

    val updatesCard: @Composable () -> Unit = {
        GitHubUpdatesSettingsCard(
            settings = settings,
            updateCheckState = uiState.updateCheckState,
            githubRepoInput = githubRepoInput,
            githubTokenInput = githubTokenInput,
            onRepoChange = { githubRepoInput = it },
            onTokenChange = { githubTokenInput = it },
            onSetIncludePreReleases = onSetIncludePreReleases,
            onSetAutoCheckUpdates = onSetAutoCheckUpdates,
            onSaveAndCheck = {
                onSaveGitHubAndCheckUpdates(
                    githubRepoInput,
                    githubTokenInput,
                    settings.includePreReleases,
                    settings.autoCheckUpdates
                )
            },
            onOpenUpdateDialog = onOpenUpdateDialog
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
    ) {
        // Sticky L2/R2-switchable 5-Category Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp)
                .horizontalScroll(rememberScrollState())
                .testTag("settings_category_bar"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = "L2/R2",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            SettingsCategory.entries.forEach { category ->
                FilterChip(
                    selected = activeCategory == category,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category.label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_tab_${category.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_list"),
            contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (activeCategory) {
                SettingsCategory.GENERAL -> {
                    if (adaptiveLayout.useTwoColumnSettings) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) { displayAndControlsCard() }
                                Box(modifier = Modifier.weight(1f)) { permissionsHubCard() }
                            }
                        }
                    } else {
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { displayAndControlsCard() } }
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { permissionsHubCard() } }
                    }
                }

                SettingsCategory.CONTROLLER -> {
                    item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { controllerAudioCard() } }
                }

                SettingsCategory.EMULATORS -> {
                    item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { emulatorManagerCard() } }
                }

                SettingsCategory.STORAGE_BACKUP -> {
                    if (adaptiveLayout.useTwoColumnSettings) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) { storageCard() }
                                Box(modifier = Modifier.weight(1f)) { scraperCard() }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) { backupHubCard() }
                                Box(modifier = Modifier.weight(1f)) { maintenanceCard() }
                            }
                        }
                    } else {
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { storageCard() } }
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { scraperCard() } }
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { backupHubCard() } }
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { maintenanceCard() } }
                    }
                }

                SettingsCategory.ACCOUNTS -> {
                    if (adaptiveLayout.useTwoColumnSettings) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) { rommCard() }
                                Box(modifier = Modifier.weight(1f)) { raCard() }
                            }
                        }
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { updatesCard() } }
                    } else {
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { rommCard() } }
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { raCard() } }
                        item { Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { updatesCard() } }
                    }
                }
            }
        }
    }

    // Cancel-first confirmation dialog before restoring koreds_backup.json
    val pendingBackup = uiState.pendingFullBackupRestore
    if (pendingBackup != null) {
        KoreAlertDialog(
            onDismissRequest = onCancelFullBackupRestore,
            title = { Text("Restore Full Backup?") },
            text = {
                Text(
                    "Found koreds_backup.json containing:\n" +
                        "• ${pendingBackup.consoleOverrides.size} console emulator rule(s)\n" +
                        "• ${pendingBackup.games.size} game metadata / playtime / favorite record(s)\n" +
                        "• ${pendingBackup.collections.size} custom collection(s)\n\n" +
                        "Your API keys and login tokens will stay untouched."
                )
            },
            dismissButton = {
                TextButton(
                    onClick = onCancelFullBackupRestore,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmFullBackupRestore,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_restore_backup_button")
                ) {
                    Text("Restore Now")
                }
            }
        )
    }
}

@Composable
internal fun SettingsCard(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                icon()
                Text(text = title, style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

internal fun resolveDirectoryPathFromTreeUri(treeUri: Uri): String? {
    val seg = treeUri.lastPathSegment ?: return null
    return when {
        seg.startsWith("primary:") -> "/storage/emulated/0/${seg.removePrefix("primary:")}"
        seg.contains(":") -> {
            val parts = seg.split(":", limit = 2)
            "/storage/${parts[0]}/${parts[1]}"
        }
        else -> null
    }
}
