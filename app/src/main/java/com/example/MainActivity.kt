package com.example

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FaceButtonLayout
import com.example.ui.KoreTab
import com.example.ui.KoreViewModel
import com.example.ui.components.ControllerPromptBar
import com.example.ui.dualscreen.BottomCompanionDeck
import com.example.ui.dualscreen.DualScreenController
import com.example.ui.screens.CloudLibraryScreen
import com.example.ui.screens.LocalLibraryScreen
import com.example.ui.screens.RetroAchievementsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.KoreDSTheme

class MainActivity : ComponentActivity() {
    private val viewModel: KoreViewModel by viewModels {
        KoreViewModel.factory(applicationContext)
    }

    private var dualScreenController: DualScreenController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        dualScreenController = DualScreenController(
            context = this,
            lifecycleOwner = this,
            viewModelStoreOwner = this,
            savedStateRegistryOwner = this,
            onSecondaryConnectionChanged = { connected ->
                viewModel.setHardwareSecondaryConnected(connected)
            },
            secondaryContent = {
                KoreDSTheme {
                    SecondaryPresentationRoot(
                        viewModel = viewModel,
                        onReleaseSecondary = { dualScreenController?.releasePresentation() }
                    )
                }
            }
        )

        setContent {
            KoreDSTheme {
                KoreDSAppShell(
                    viewModel = viewModel,
                    onReleaseSecondaryDisplay = { dualScreenController?.releasePresentation() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshStoragePermissionState()
        dualScreenController?.start()
    }

    override fun onStop() {
        // Release secondary Presentation whenever leaving KoreDS so DS/3DS emulators can claim 2nd screen
        dualScreenController?.releasePresentation()
        super.onStop()
    }

    override fun onDestroy() {
        dualScreenController?.stop()
        super.onDestroy()
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val currentFocusView = currentFocus
        val isTextEditing = currentFocusView is EditText

        if (!isTextEditing && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    viewModel.cycleTab(-1)
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    viewModel.cycleTab(1)
                    return true
                }
                KeyEvent.KEYCODE_BUTTON_B -> {
                    val layout = viewModel.settings.value.buttonLayout
                    if (layout == FaceButtonLayout.XBOX) {
                        if (viewModel.handleBackAction()) return true
                    } else {
                        // Nintendo layout: physical East button (often KEYCODE_BUTTON_B) acts as Confirm
                        val syntheticConfirm = KeyEvent(event.downTime, event.eventTime, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 0)
                        super.dispatchKeyEvent(syntheticConfirm)
                        super.dispatchKeyEvent(KeyEvent(event.downTime, event.eventTime, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER, 0))
                        return true
                    }
                }
                KeyEvent.KEYCODE_BUTTON_A -> {
                    val layout = viewModel.settings.value.buttonLayout
                    if (layout == FaceButtonLayout.NINTENDO) {
                        // Nintendo layout: physical South button acts as Back
                        if (viewModel.handleBackAction()) return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun SecondaryPresentationRoot(
    viewModel: KoreViewModel,
    onReleaseSecondary: () -> Unit
) {
    val highlightedGame by viewModel.highlightedGame.collectAsStateWithLifecycle()
    val highlightedConsoleSlug by viewModel.highlightedConsoleSlug.collectAsStateWithLifecycle()
    val consoleFolders by viewModel.consoleFolders.collectAsStateWithLifecycle()
    val raDetail by viewModel.highlightedRaDetail.collectAsStateWithLifecycle()
    val isLoadingRa by viewModel.isLoadingHighlightedRa.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val scrapeProgress by viewModel.scrapeProgress.collectAsStateWithLifecycle()

    val highlightedFolder = consoleFolders.firstOrNull { it.system.slug == highlightedConsoleSlug }

    BottomCompanionDeck(
        highlightedGame = highlightedGame,
        highlightedConsole = highlightedFolder,
        raDetail = raDetail,
        isLoadingRa = isLoadingRa,
        isRaConfigured = settings.isRaConfigured,
        downloads = downloads,
        scrapeProgress = scrapeProgress,
        onLaunchGame = { game -> viewModel.launchGame(game, onReleaseSecondary) },
        onScrapeGame = { game -> viewModel.scrapeSingleGame(game) },
        onPickEmulator = { game ->
            viewModel.openEmulatorPickerForGame(game)
        },
        onOpenConsole = { slug ->
            viewModel.selectTab(KoreTab.LOCAL_LIBRARY)
            viewModel.openConsoleFolder(slug)
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun KoreDSAppShell(
    viewModel: KoreViewModel,
    onReleaseSecondaryDisplay: () -> Unit
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hardwareSecondary by viewModel.hardwareSecondaryConnected.collectAsStateWithLifecycle()
    val consoleFolders by viewModel.consoleFolders.collectAsStateWithLifecycle()
    val selectedConsoleSlug by viewModel.selectedConsoleSlug.collectAsStateWithLifecycle()
    val activeConsoleGames by viewModel.activeConsoleGames.collectAsStateWithLifecycle()
    val allGames by viewModel.allGames.collectAsStateWithLifecycle()
    val highlightedConsoleSlug by viewModel.highlightedConsoleSlug.collectAsStateWithLifecycle()
    val highlightedGame by viewModel.highlightedGame.collectAsStateWithLifecycle()
    val highlightedRaDetail by viewModel.highlightedRaDetail.collectAsStateWithLifecycle()
    val isLoadingHighlightedRa by viewModel.isLoadingHighlightedRa.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val hasAllFilesAccess by viewModel.hasAllFilesAccess.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val missingEmulatorPrompt by viewModel.missingEmulatorPrompt.collectAsStateWithLifecycle()
    val scrapeProgress by viewModel.scrapeProgress.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()

    val rommPlatforms by viewModel.rommPlatforms.collectAsStateWithLifecycle()
    val selectedCloudPlatform by viewModel.selectedCloudPlatform.collectAsStateWithLifecycle()
    val cloudRoms by viewModel.cloudRoms.collectAsStateWithLifecycle()
    val isCloudLoading by viewModel.isCloudLoading.collectAsStateWithLifecycle()
    val cloudError by viewModel.cloudError.collectAsStateWithLifecycle()

    val raProfile by viewModel.raProfile.collectAsStateWithLifecycle()
    val isRaLoading by viewModel.isRaLoading.collectAsStateWithLifecycle()
    val raError by viewModel.raError.collectAsStateWithLifecycle()

    val showSplitPreview = !hardwareSecondary && settings.splitDualScreenSimulator
    val isAnyDualCompanionVisible = hardwareSecondary || showSplitPreview

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            KoreTopDeckHeader(
                hardwareSecondaryConnected = hardwareSecondary,
                splitSimulatorActive = showSplitPreview,
                onToggleSplitSimulator = { viewModel.toggleSplitSimulator() }
            )
        },
        bottomBar = {
            Column {
                ControllerPromptBar(buttonLayout = settings.buttonLayout)
                KoreBottomNavigationBar(
                    currentTab = currentTab,
                    onSelectTab = { viewModel.selectTab(it) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Non-blocking Status Banner
            AnimatedVisibility(visible = statusBanner != null) {
                statusBanner?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.clearStatusBanner() }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss notification",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Upper Deck Main Content (6.0" Top Screen on AYN Thor)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (showSplitPreview) 0.57f else 1f)
            ) {
                when (currentTab) {
                    KoreTab.LOCAL_LIBRARY -> LocalLibraryScreen(
                        consoleFolders = consoleFolders,
                        selectedConsoleSlug = selectedConsoleSlug,
                        activeConsoleGames = activeConsoleGames,
                        allGames = allGames,
                        highlightedConsoleSlug = highlightedConsoleSlug,
                        highlightedGame = highlightedGame,
                        searchQuery = searchQuery,
                        sortOrder = sortOrder,
                        isScanning = isScanning,
                        hasAllFilesAccess = hasAllFilesAccess,
                        hapticsEnabled = settings.focusHapticsEnabled,
                        isDualCompanionVisible = isAnyDualCompanionVisible,
                        scrapeProgress = scrapeProgress,
                        installedApps = installedApps,
                        missingEmulatorPrompt = missingEmulatorPrompt,
                        onSearchQueryChanged = viewModel::setSearchQuery,
                        onSortOrderChanged = viewModel::setSortOrder,
                        onConsoleFocused = viewModel::onConsoleHighlighted,
                        onOpenConsole = viewModel::openConsoleFolder,
                        onCloseConsole = viewModel::closeConsoleFolder,
                        onGameFocused = viewModel::onGameHighlighted,
                        onLaunchGame = { game -> viewModel.launchGame(game, onReleaseSecondaryDisplay) },
                        onScrapeSingleGame = viewModel::scrapeSingleGame,
                        onScrapeConsoleOrAll = { slug -> viewModel.scrapeAllGames(onlyMissing = true, consoleSlugFilter = slug) },
                        onScanFolders = { viewModel.scanLibrary(silent = false) },
                        onGenerateSlugFolders = { viewModel.createConsoleFoldersInRoot() },
                        onToggleAndroidApp = viewModel::toggleInstalledAndroidGame,
                        onSetCustomConsoleCover = viewModel::setCustomConsoleCover,
                        onAssignConsoleEmulator = viewModel::assignEmulatorForConsole,
                        onAssignGameEmulatorAndLaunch = { game, pkg ->
                            viewModel.assignEmulatorForGameAndLaunch(game, pkg, onReleaseSecondaryDisplay)
                        },
                        onDismissMissingEmulator = viewModel::dismissMissingEmulatorPrompt,
                        onNavigateToSettings = { viewModel.selectTab(KoreTab.SETTINGS) },
                        onRefreshStoragePermission = viewModel::refreshStoragePermissionState
                    )

                    KoreTab.CLOUD_LIBRARY -> CloudLibraryScreen(
                        isRommConfigured = settings.isRommConfigured,
                        rommServerUrl = settings.rommBaseUrl,
                        platforms = rommPlatforms,
                        selectedPlatform = selectedCloudPlatform,
                        cloudRoms = cloudRoms,
                        localGames = allGames,
                        downloads = downloads,
                        isLoading = isCloudLoading,
                        errorMessage = cloudError,
                        hapticsEnabled = settings.focusHapticsEnabled,
                        onRefreshPlatforms = { viewModel.refreshRommPlatforms() },
                        onOpenPlatform = viewModel::openCloudPlatform,
                        onClosePlatform = viewModel::closeCloudPlatform,
                        onDownloadRom = viewModel::downloadRommItem,
                        onNavigateToSettings = { viewModel.selectTab(KoreTab.SETTINGS) },
                        onNavigateHome = { viewModel.selectTab(KoreTab.LOCAL_LIBRARY) }
                    )

                    KoreTab.RETRO_ACHIEVEMENTS -> RetroAchievementsScreen(
                        isConfigured = settings.isRaConfigured,
                        profile = raProfile,
                        isLoading = isRaLoading,
                        errorMessage = raError,
                        onRefresh = { viewModel.refreshRetroAchievementsProfile() },
                        onNavigateToSettings = { viewModel.selectTab(KoreTab.SETTINGS) },
                        onNavigateHome = { viewModel.selectTab(KoreTab.LOCAL_LIBRARY) }
                    )

                    KoreTab.SETTINGS -> SettingsScreen(
                        settings = settings,
                        hasAllFilesAccess = hasAllFilesAccess,
                        hardwareSecondaryConnected = hardwareSecondary,
                        scrapeProgress = scrapeProgress,
                        onToggleSplitSimulator = viewModel::toggleSplitSimulator,
                        onSetButtonLayout = viewModel::setButtonLayout,
                        onSetFocusHaptics = viewModel::setFocusHaptics,
                        onSaveRootPathAndScan = viewModel::updateRootPathAndScan,
                        onGenerateSlugFolders = { path -> viewModel.createConsoleFoldersInRoot(path) },
                        onScrapeMissing = { viewModel.scrapeAllGames(onlyMissing = true) },
                        onRescrapeAll = { viewModel.scrapeAllGames(onlyMissing = false) },
                        onConnectRomm = viewModel::loginToRomm,
                        onSaveRaAccount = viewModel::saveAndSyncRetroAchievements,
                        onClearCredentials = viewModel::clearSavedCredentials,
                        onRefreshStoragePermission = viewModel::refreshStoragePermissionState,
                        onNavigateHome = { viewModel.selectTab(KoreTab.LOCAL_LIBRARY) }
                    )
                }
            }

            // In-App Dual-Screen Split Simulator Lower Deck (when physical 2nd screen is absent & toggle enabled)
            if (showSplitPreview) {
                // Clamshell Hinge Visual Separator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(MaterialTheme.colorScheme.outline)
                )
                val highlightedFolder = consoleFolders.firstOrNull { it.system.slug == highlightedConsoleSlug }
                BottomCompanionDeck(
                    highlightedGame = highlightedGame,
                    highlightedConsole = highlightedFolder,
                    raDetail = highlightedRaDetail,
                    isLoadingRa = isLoadingHighlightedRa,
                    isRaConfigured = settings.isRaConfigured,
                    downloads = downloads,
                    scrapeProgress = scrapeProgress,
                    onLaunchGame = { game -> viewModel.launchGame(game, onReleaseSecondaryDisplay) },
                    onScrapeGame = viewModel::scrapeSingleGame,
                    onPickEmulator = { game -> viewModel.openEmulatorPickerForGame(game) },
                    onOpenConsole = { slug ->
                        viewModel.selectTab(KoreTab.LOCAL_LIBRARY)
                        viewModel.openConsoleFolder(slug)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.43f)
                )
            }
        }
    }
}

@Composable
private fun KoreTopDeckHeader(
    hardwareSecondaryConnected: Boolean,
    splitSimulatorActive: Boolean,
    onToggleSplitSimulator: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val badgeText = when {
                    hardwareSecondaryConnected -> stringResource(R.string.dual_screen_hardware_active)
                    splitSimulatorActive -> stringResource(R.string.dual_screen_sim_active)
                    else -> stringResource(R.string.dual_screen_single_mode)
                }
                val badgeColor = when {
                    hardwareSecondaryConnected -> CloudEmerald
                    splitSimulatorActive -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                if (!hardwareSecondaryConnected) {
                    IconButton(
                        onClick = onToggleSplitSimulator,
                        modifier = Modifier.testTag("split_simulator_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerticalSplit,
                            contentDescription = stringResource(R.string.toggle_split_preview_cd),
                            tint = if (splitSimulatorActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KoreBottomNavigationBar(
    currentTab: KoreTab,
    onSelectTab: (KoreTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            selected = currentTab == KoreTab.LOCAL_LIBRARY,
            onClick = { onSelectTab(KoreTab.LOCAL_LIBRARY) },
            icon = {
                Icon(
                    imageVector = if (currentTab == KoreTab.LOCAL_LIBRARY) {
                        Icons.Filled.SportsEsports
                    } else {
                        Icons.Outlined.SportsEsports
                    },
                    contentDescription = stringResource(R.string.tab_local_library)
                )
            },
            label = { Text(stringResource(R.string.tab_local_library), maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("tab_local_library")
        )

        NavigationBarItem(
            selected = currentTab == KoreTab.CLOUD_LIBRARY,
            onClick = { onSelectTab(KoreTab.CLOUD_LIBRARY) },
            icon = {
                Icon(
                    imageVector = if (currentTab == KoreTab.CLOUD_LIBRARY) {
                        Icons.Filled.Cloud
                    } else {
                        Icons.Outlined.Cloud
                    },
                    contentDescription = stringResource(R.string.tab_cloud_library)
                )
            },
            label = { Text(stringResource(R.string.tab_cloud_library), maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("tab_cloud_library")
        )

        NavigationBarItem(
            selected = currentTab == KoreTab.RETRO_ACHIEVEMENTS,
            onClick = { onSelectTab(KoreTab.RETRO_ACHIEVEMENTS) },
            icon = {
                Icon(
                    imageVector = if (currentTab == KoreTab.RETRO_ACHIEVEMENTS) {
                        Icons.Filled.EmojiEvents
                    } else {
                        Icons.Outlined.EmojiEvents
                    },
                    contentDescription = stringResource(R.string.tab_retro_achievements)
                )
            },
            label = { Text(stringResource(R.string.tab_retro_achievements), maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("tab_retro_achievements")
        )

        NavigationBarItem(
            selected = currentTab == KoreTab.SETTINGS,
            onClick = { onSelectTab(KoreTab.SETTINGS) },
            icon = {
                Icon(
                    imageVector = if (currentTab == KoreTab.SETTINGS) {
                        Icons.Filled.Settings
                    } else {
                        Icons.Outlined.Settings
                    },
                    contentDescription = stringResource(R.string.tab_settings)
                )
            },
            label = { Text(stringResource(R.string.tab_settings), maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag("tab_settings")
        )
    }
}

