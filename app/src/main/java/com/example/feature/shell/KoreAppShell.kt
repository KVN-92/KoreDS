package com.example.feature.shell

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.plugins.KoreTab
import com.example.data.local.DisplayMode
import com.example.data.local.GameEntity
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.DownloadStatus
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.UpdateCheckState
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.AndroidAppsScreen
import com.example.feature.cloud.CloudLibraryViewModel
import com.example.feature.companion.CompanionDeckHost
import com.example.feature.downloads.DownloadsScreen
import com.example.feature.emulator.DynamicLegendHint
import com.example.feature.emulator.EmulatorManagerScreen
import com.example.feature.emulator.UnifiedEmulatorPickerDialog
import com.example.feature.gamecompanion.GameCompanionDeck
import com.example.feature.gamecompanion.GameCompanionSettingsCard
import com.example.feature.gamecompanion.GameCompanionUiState
import com.example.feature.gamecompanion.GameCompanionViewModel
import com.example.feature.gamecompanion.SecondaryDisplayLauncher
import com.example.feature.gamecompanion.rememberCompanionSafActions
import com.example.feature.home.HomeHubActions
import com.example.feature.home.HomeHubSettingsCard
import com.example.feature.home.HomeHubSheet
import com.example.feature.home.HomeHubUiState
import com.example.feature.home.HomeHubViewModel
import com.example.feature.home.HomeScreen
import com.example.feature.home.HomeTopBarActions
import com.example.feature.home.toHomeHubActions
import com.example.feature.library.CollectionsManagerDialog
import com.example.feature.library.LibraryShelf
import com.example.feature.library.LocalLibraryScreen
import com.example.feature.library.LocalLibraryViewModel
import com.example.feature.library.MissingEmulatorPrompt
import com.example.feature.library.PerGameMetadataEditorDialog
import com.example.feature.library.QuickGameActionSheetDialog
import com.example.feature.library.SurpriseMeDialog
import com.example.feature.retroachievements.RetroAchievementsViewModel
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsViewModel
import com.example.feature.thor.VirtualGamepadSink
import com.example.feature.thor.VirtualThorControllerDeck
import com.example.feature.thor.VirtualThorGeometry
import com.example.model.ConsoleCatalog
import com.example.system.VoiceSearchController
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.computeAdaptiveLayout
import com.example.ui.components.FloatingCornerPromptsOverlay
import com.example.ui.components.GitHubUpdateDialog
import com.example.ui.components.KoreAtmosphericBackdrop
import com.example.ui.components.KoreConsoleBootOverlay
import com.example.ui.components.KoreGameLaunchSurgeOverlay
import com.example.ui.components.LocalTopScreenModalHost
import com.example.ui.components.TopScreenModalHostState
import com.example.ui.components.TopScreenModalOverlayHost
import com.example.ui.screens.CloudLibraryScreen
import com.example.ui.screens.RetroAchievementsScreen
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.LocalNavDirectionImpulse
import com.example.ui.theme.consoleAccentColor
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import androidx.compose.runtime.rememberCoroutineScope
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

/**
 * Root host for the primary display (MainActivity window).
 * Handles Single-Screen mode, Unswapped/Swapped Hardware Dual-Screen mode (with automatic
 * disconnect failsafe back to primary), and Unswapped/Swapped Split Dual-Screen mode.
 */
@Composable
fun PrimaryDisplayHost(
    shellViewModel: ShellViewModel,
    libraryViewModel: LocalLibraryViewModel,
    cloudViewModel: CloudLibraryViewModel,
    raViewModel: RetroAchievementsViewModel,
    settingsViewModel: SettingsViewModel,
    onPrepareSecondaryDisplay: (
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean?
    ) -> Unit,
    gameCompanionViewModel: GameCompanionViewModel? = null,
    homeHubViewModel: HomeHubViewModel? = null,
    onToggleSecondaryManualSleep: () -> Unit = {},
    getSecondaryDisplayId: () -> Int? = { null },
    onReturnToKoreDs: () -> Unit = {},
    virtualGamepadSink: VirtualGamepadSink = VirtualGamepadSink()
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val shellState by shellViewModel.uiState.collectAsStateWithLifecycle()
    val physicalHardwareSecondary = shellState.physicalHardwareSecondaryConnected
    val voiceTranscript by shellViewModel.voiceTranscript.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose {
            shellViewModel.setPortraitThorRigActive(false)
        }
    }

    // Route live SpeechRecognizer transcript results cleanly into global game search
    LaunchedEffect(voiceTranscript) {
        val spoken = shellViewModel.consumeVoiceTranscript()
        if (!spoken.isNullOrBlank()) {
            libraryViewModel.setSearchQuery(spoken)
        }
    }

    val isPhysicalDualScreenActive = settings.isDualScreenModeActive(physicalHardwareSecondary)
    val usePhysicalHardwareDualScreen = isPhysicalDualScreenActive && physicalHardwareSecondary
    val useSplitDualScreen = isPhysicalDualScreenActive && !physicalHardwareSecondary
    val swapActive = settings.swapPrimaryAndSecondaryScreens

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isPhonePortraitThorSim = VirtualThorGeometry.isPortraitThorRigEligible(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            physicalHardwareSecondaryConnected = physicalHardwareSecondary
        )
        SideEffect {
            shellViewModel.setPortraitThorRigActive(isPhonePortraitThorSim)
        }

        val outerDensity = LocalDensity.current
        val isImeVisible = WindowInsets.ime.getBottom(outerDensity) > 0
        val activeWindowInsets = if (settings.immersiveMode) {
            WindowInsets.displayCutout
        } else {
            WindowInsets.safeDrawing
        }
        var showBootOverlay by rememberSaveable { mutableStateOf(true) }

        when {
            usePhysicalHardwareDualScreen && swapActive -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(activeWindowInsets)
                        .testTag("primary_swapped_companion_host")
                ) {
                    CompanionDeckHost(
                        shellViewModel = shellViewModel,
                        libraryViewModel = libraryViewModel,
                        cloudViewModel = cloudViewModel,
                        raViewModel = raViewModel,
                        settingsViewModel = settingsViewModel,
                        gameCompanionViewModel = gameCompanionViewModel,
                        homeHubViewModel = homeHubViewModel,
                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                        onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                        getSecondaryDisplayId = getSecondaryDisplayId,
                        onReturnToKoreDs = onReturnToKoreDs,
                        allowRuntimePermissionLaunchers = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            isPhonePortraitThorSim -> {
                val singleScreenOff = settings.displayMode == DisplayMode.SINGLE_SCREEN
                val effectiveDualActive = !singleScreenOff
                val effectiveSwap = effectiveDualActive && swapActive
                val imeScrollState = rememberScrollState()

                LaunchedEffect(isImeVisible, shellState.isCompanionSearchEditing, effectiveSwap) {
                    if (isImeVisible && shellState.isCompanionSearchEditing && !effectiveSwap) {
                        imeScrollState.animateScrollTo(imeScrollState.maxValue)
                    } else if (!isImeVisible && imeScrollState.value != 0) {
                        imeScrollState.scrollTo(0)
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .windowInsetsPadding(activeWindowInsets)
                        .windowInsetsPadding(WindowInsets.ime)
                        .testTag("portrait_thor_simulator_host")
                ) {
                    val rigMetrics = VirtualThorGeometry.computePortraitRigMetrics(
                        availableWidth = maxWidth,
                        availableHeight = maxHeight,
                        isImeVisible = isImeVisible
                    )
                    val frameWidthPx = with(outerDensity) { rigMetrics.frameWidth.toPx() }
                    val topThorDensity = remember(frameWidthPx) {
                        VirtualThorGeometry.topScreenDensity(frameWidthPx)
                    }
                    val companionThorDensity = remember(frameWidthPx) {
                        VirtualThorGeometry.companionScreenDensity(frameWidthPx)
                    }

                    val renderSimulatedSecondarySurface: @Composable () -> Unit = {
                        when {
                            singleScreenOff -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black)
                                        .focusProperties { canFocus = false }
                                        .testTag("thor_secondary_powered_off")
                                )
                            }
                            shellState.isSecondaryManuallySleeping -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black)
                                        .focusProperties { canFocus = false }
                                        .clickable { shellViewModel.reclaimSimulatedSecondaryDisplay() }
                                        .testTag("thor_secondary_sleeping")
                                )
                            }
                            shellState.isSecondaryReleasedForLaunch -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black)
                                        .focusProperties { canFocus = false }
                                        .testTag("thor_secondary_released_for_launch")
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .focusProperties { canFocus = false }
                                ) {
                                    CompanionDeckHost(
                                        shellViewModel = shellViewModel,
                                        libraryViewModel = libraryViewModel,
                                        cloudViewModel = cloudViewModel,
                                        raViewModel = raViewModel,
                                        settingsViewModel = settingsViewModel,
                                        gameCompanionViewModel = gameCompanionViewModel,
                                        homeHubViewModel = homeHubViewModel,
                                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                                        onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                                        getSecondaryDisplayId = getSecondaryDisplayId,
                                        onReturnToKoreDs = onReturnToKoreDs,
                                        allowRuntimePermissionLaunchers = true,
                                        forceLocalGameOverlay = shellState.isSecondaryOverlayActive,
                                        simulatedHardwareSecondary = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = if (isImeVisible) {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(imeScrollState)
                            } else {
                                Modifier.fillMaxWidth()
                            },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(rigMetrics.frameWidth)
                                    .height(rigMetrics.topScreenHeight)
                                    .background(MaterialTheme.colorScheme.background)
                                    .testTag("thor_top_16_9_frame")
                            ) {
                                CompositionLocalProvider(LocalDensity provides topThorDensity) {
                                    if (effectiveSwap) {
                                        renderSimulatedSecondarySurface()
                                    } else {
                                        MainAppDeck(
                                            shellViewModel = shellViewModel,
                                            libraryViewModel = libraryViewModel,
                                            cloudViewModel = cloudViewModel,
                                            raViewModel = raViewModel,
                                            settingsViewModel = settingsViewModel,
                                            gameCompanionViewModel = gameCompanionViewModel,
                                            homeHubViewModel = homeHubViewModel,
                                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                                            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                                            getSecondaryDisplayId = getSecondaryDisplayId,
                                            applySafeDrawingInsets = false,
                                            simulatedHardwareSecondary = true,
                                            constrainModalsToTopScreen = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(rigMetrics.frameWidth)
                                    .height(rigMetrics.hingeHeight)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF141923),
                                                Color(0xFF283347),
                                                KoreCyan.copy(alpha = 0.45f),
                                                Color(0xFF283347),
                                                Color(0xFF141923)
                                            )
                                        )
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .width(rigMetrics.frameWidth)
                                    .height(rigMetrics.companionScreenHeight)
                                    .background(
                                        if (singleScreenOff ||
                                            shellState.isSecondaryManuallySleeping ||
                                            shellState.isSecondaryReleasedForLaunch
                                        ) {
                                            Color.Black
                                        } else {
                                            MaterialTheme.colorScheme.background
                                        }
                                    )
                                    .testTag("thor_middle_31_27_frame")
                            ) {
                                CompositionLocalProvider(LocalDensity provides companionThorDensity) {
                                    if (effectiveSwap) {
                                        MainAppDeck(
                                            shellViewModel = shellViewModel,
                                            libraryViewModel = libraryViewModel,
                                            cloudViewModel = cloudViewModel,
                                            raViewModel = raViewModel,
                                            settingsViewModel = settingsViewModel,
                                            gameCompanionViewModel = gameCompanionViewModel,
                                            homeHubViewModel = homeHubViewModel,
                                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                                            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                                            getSecondaryDisplayId = getSecondaryDisplayId,
                                            applySafeDrawingInsets = false,
                                            simulatedHardwareSecondary = true,
                                            constrainModalsToTopScreen = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        renderSimulatedSecondarySurface()
                                    }
                                }
                            }
                        }

                        if (!isImeVisible) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rigMetrics.deckDividerHeight)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rigMetrics.controllerDeckHeight)
                                    .focusProperties { canFocus = false }
                            ) {
                                VirtualThorControllerDeck(
                                    sink = virtualGamepadSink,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    uiSoundsEnabled = settings.uiSoundsEnabled,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            useSplitDualScreen -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(activeWindowInsets)
                        .testTag("split_dual_screen_host")
                ) {
                    if (swapActive) {
                        CompanionDeckHost(
                            shellViewModel = shellViewModel,
                            libraryViewModel = libraryViewModel,
                            cloudViewModel = cloudViewModel,
                            raViewModel = raViewModel,
                            settingsViewModel = settingsViewModel,
                            gameCompanionViewModel = gameCompanionViewModel,
                            homeHubViewModel = homeHubViewModel,
                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                            getSecondaryDisplayId = getSecondaryDisplayId,
                            onReturnToKoreDs = onReturnToKoreDs,
                            allowRuntimePermissionLaunchers = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.43f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        MainAppDeck(
                            shellViewModel = shellViewModel,
                            libraryViewModel = libraryViewModel,
                            cloudViewModel = cloudViewModel,
                            raViewModel = raViewModel,
                            settingsViewModel = settingsViewModel,
                            gameCompanionViewModel = gameCompanionViewModel,
                            homeHubViewModel = homeHubViewModel,
                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                            getSecondaryDisplayId = getSecondaryDisplayId,
                            applySafeDrawingInsets = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.57f)
                        )
                    } else {
                        MainAppDeck(
                            shellViewModel = shellViewModel,
                            libraryViewModel = libraryViewModel,
                            cloudViewModel = cloudViewModel,
                            raViewModel = raViewModel,
                            settingsViewModel = settingsViewModel,
                            gameCompanionViewModel = gameCompanionViewModel,
                            homeHubViewModel = homeHubViewModel,
                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                            getSecondaryDisplayId = getSecondaryDisplayId,
                            applySafeDrawingInsets = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.57f)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        val portraitCompanionModalHost = remember { TopScreenModalHostState() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.43f)
                        ) {
                            CompositionLocalProvider(LocalTopScreenModalHost provides portraitCompanionModalHost) {
                                CompanionDeckHost(
                                    shellViewModel = shellViewModel,
                                    libraryViewModel = libraryViewModel,
                                    cloudViewModel = cloudViewModel,
                                    raViewModel = raViewModel,
                                    settingsViewModel = settingsViewModel,
                                    gameCompanionViewModel = gameCompanionViewModel,
                                    homeHubViewModel = homeHubViewModel,
                                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                                    onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                                    getSecondaryDisplayId = getSecondaryDisplayId,
                                    onReturnToKoreDs = onReturnToKoreDs,
                                    allowRuntimePermissionLaunchers = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            TopScreenModalOverlayHost(
                                state = portraitCompanionModalHost,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            else -> {
                MainAppDeck(
                    shellViewModel = shellViewModel,
                    libraryViewModel = libraryViewModel,
                    cloudViewModel = cloudViewModel,
                    raViewModel = raViewModel,
                    settingsViewModel = settingsViewModel,
                    gameCompanionViewModel = gameCompanionViewModel,
                    homeHubViewModel = homeHubViewModel,
                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                    onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                    getSecondaryDisplayId = getSecondaryDisplayId,
                    applySafeDrawingInsets = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        KoreConsoleBootOverlay(
            visible = showBootOverlay,
            accent = LocalKoreOsTheme.current.accent,
            reduceMotion = settings.reduceMotion,
            uiSoundsEnabled = settings.uiSoundsEnabled,
            onFinished = { showBootOverlay = false }
        )
    }
}

/**
 * Root host for the hardware secondary Presentation display (e.g., AYN Thor 3.92" bottom screen).
 */
@Composable
fun SecondaryDisplayHost(
    shellViewModel: ShellViewModel,
    libraryViewModel: LocalLibraryViewModel,
    cloudViewModel: CloudLibraryViewModel,
    raViewModel: RetroAchievementsViewModel,
    settingsViewModel: SettingsViewModel,
    onPrepareSecondaryDisplay: (
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean?
    ) -> Unit,
    gameCompanionViewModel: GameCompanionViewModel? = null,
    homeHubViewModel: HomeHubViewModel? = null,
    onToggleSecondaryManualSleep: () -> Unit = {},
    getSecondaryDisplayId: () -> Int? = { null },
    onReturnToKoreDs: () -> Unit = {}
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val hardwareSecondary by shellViewModel.hardwareSecondaryConnected.collectAsStateWithLifecycle()
    val isDualScreenActive = settings.isDualScreenModeActive(hardwareSecondary)
    val swapActive = isDualScreenActive && settings.swapPrimaryAndSecondaryScreens

    if (swapActive) {
        MainAppDeck(
            shellViewModel = shellViewModel,
            libraryViewModel = libraryViewModel,
            cloudViewModel = cloudViewModel,
            raViewModel = raViewModel,
            settingsViewModel = settingsViewModel,
            gameCompanionViewModel = gameCompanionViewModel,
            homeHubViewModel = homeHubViewModel,
            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
            getSecondaryDisplayId = getSecondaryDisplayId,
            applySafeDrawingInsets = false,
            modifier = Modifier
                .fillMaxSize()
                .testTag("secondary_swapped_main_host")
        )
    } else {
        val secondaryCompanionModalHost = remember { TopScreenModalHostState() }
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalTopScreenModalHost provides secondaryCompanionModalHost) {
                CompanionDeckHost(
                    shellViewModel = shellViewModel,
                    libraryViewModel = libraryViewModel,
                    cloudViewModel = cloudViewModel,
                    raViewModel = raViewModel,
                    settingsViewModel = settingsViewModel,
                    gameCompanionViewModel = gameCompanionViewModel,
                    homeHubViewModel = homeHubViewModel,
                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                    onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                    getSecondaryDisplayId = getSecondaryDisplayId,
                    onReturnToKoreDs = onReturnToKoreDs,
                    allowRuntimePermissionLaunchers = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            TopScreenModalOverlayHost(
                state = secondaryCompanionModalHost,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun MainAppDeck(
    shellViewModel: ShellViewModel,
    libraryViewModel: LocalLibraryViewModel,
    cloudViewModel: CloudLibraryViewModel,
    raViewModel: RetroAchievementsViewModel,
    settingsViewModel: SettingsViewModel,
    onPrepareSecondaryDisplay: (
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean?
    ) -> Unit,
    modifier: Modifier = Modifier,
    gameCompanionViewModel: GameCompanionViewModel? = null,
    homeHubViewModel: HomeHubViewModel? = null,
    @Suppress("UNUSED_PARAMETER")
    onToggleSecondaryManualSleep: () -> Unit = {},
    getSecondaryDisplayId: () -> Int? = { null },
    applySafeDrawingInsets: Boolean = true,
    simulatedHardwareSecondary: Boolean = false,
    @Suppress("UNUSED_PARAMETER")
    constrainModalsToTopScreen: Boolean = false
) {
    // Root Back Guard: Back only dismisses open modals, IME/search editing, or Emulator Manager -> Settings.
    // Back NEVER switches top-level LB/RB pages anywhere, and never closes KoreDS accidentally.
    BackHandler(enabled = true) {
        shellViewModel.handleShellLevelBack()
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val shellState by shellViewModel.uiState.collectAsStateWithLifecycle()
    var isHomeSearchBarVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(shellState.currentTab) {
        if (shellState.currentTab != KoreTab.HOME) {
            isHomeSearchBarVisible = false
        }
    }

    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val cloudState by cloudViewModel.uiState.collectAsStateWithLifecycle()
    val raState by raViewModel.uiState.collectAsStateWithLifecycle()
    val md5VerificationState by raViewModel.md5VerificationState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val focusSearchRequestTick by shellViewModel.focusSearchRequestTick.collectAsStateWithLifecycle()
    val quickActionBarRequestTick by shellViewModel.quickActionBarRequestTick.collectAsStateWithLifecycle()
    val isSettingsTextEditing by shellViewModel.isSettingsTextEditing.collectAsStateWithLifecycle()
    val companionMedia by shellViewModel.companionMedia.collectAsStateWithLifecycle()
    val companionNotifications by shellViewModel.companionNotifications.collectAsStateWithLifecycle()
    val navDirectionImpulse by shellViewModel.lastNavDirectionImpulse.collectAsStateWithLifecycle()
    val launchSurgeScope = rememberCoroutineScope()
    var launchingGameSurge by remember { mutableStateOf<GameEntity?>(null) }
    val gameCompanionState = gameCompanionViewModel?.uiState?.collectAsStateWithLifecycle()?.value
        ?: GameCompanionUiState()
    val homeHubState = homeHubViewModel?.uiState?.collectAsStateWithLifecycle()?.value
        ?: HomeHubUiState()
    val homeHubActions = remember(homeHubViewModel, context) {
        val base = homeHubViewModel?.toHomeHubActions(context) ?: HomeHubActions()
        base.copy(
            onOpenSheet = { sheet ->
                if (sheet == HomeHubSheet.AddApp) {
                    libraryViewModel.ensureInstalledAppsLoaded()
                }
                base.onOpenSheet(sheet)
            }
        )
    }

    val settings = settingsState.settings
    val availableRelease = (settingsState.updateCheckState as? UpdateCheckState.UpdateAvailable)?.release

    val refreshPermissionsAndStatus = {
        settingsViewModel.refreshPermissions()
        shellViewModel.refreshQuickStatus()
    }

    val selectTabCoordinated: (KoreTab) -> Unit = { tab ->
        if (shellState.currentTab != tab) {
            UiSoundEngine.play(UiSoundEffect.PAGE_SWITCH, settings.uiSoundsEnabled)
        }
        shellViewModel.selectTab(
            tab = tab,
            onLeavingSettings = {
                settingsViewModel.setControllerTestCapturing(false)
                gameCompanionViewModel?.closeLivePreview()
            },
            onEnteringSettings = { settingsViewModel.refreshHardwareTelemetry() }
        )
    }

    val launchGameCoordinated: (GameEntity) -> Unit = { game ->
        UiSoundEngine.play(UiSoundEffect.GAME_LAUNCH, settings.uiSoundsEnabled)
        val performLaunch = {
            gameCompanionViewModel?.startLiveSession(game)
            raViewModel.onLocalGameHighlighted(game, settings)
            libraryViewModel.launchGame(
                game = game,
                currentSettings = settings,
                onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                isDualScreenActive = settings.isDualScreenModeActive(
                    shellState.hardwareSecondaryConnected || simulatedHardwareSecondary
                )
            )
        }
        if (settings.reduceMotion || launchingGameSurge != null) {
            performLaunch()
        } else {
            launchingGameSurge = game
            launchSurgeScope.launch {
                delay(240L)
                performLaunch()
                delay(80L)
                launchingGameSurge = null
            }
        }
    }

    val focusGameCoordinated: (GameEntity?) -> Unit = { game ->
        libraryViewModel.setHighlightedGame(game) { highlighted ->
            raViewModel.onLocalGameHighlighted(highlighted, settings)
        }
    }

    val triggerSurpriseMeCoordinated: (String?) -> Unit = { excludeId ->
        val picked = libraryViewModel.pickRandomGame(excludeId)
        if (picked != null) {
            shellViewModel.openSurpriseMeDialog(picked.id)
        }
    }

    val voiceFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                shellViewModel.applyVoiceSearchResult(spoken, libraryViewModel::setSearchQuery)
            }
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionsAndStatus()
        if (granted && !shellViewModel.startVoiceSearch()) {
            runCatching { voiceFallbackLauncher.launch(VoiceSearchController.createSpeechIntent()) }
        }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        refreshPermissionsAndStatus()
    }

    val triggerVoiceSearch: () -> Unit = {
        if (shellState.voiceSearchState is VoiceSearchState.Listening) {
            shellViewModel.stopVoiceSearch()
        } else if (!settingsState.permissionState.hasRecordAudioPermission) {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (!shellViewModel.startVoiceSearch()) {
            runCatching { voiceFallbackLauncher.launch(VoiceSearchController.createSpeechIntent()) }
        }
    }

    val effectiveHardwareSecondary = shellState.hardwareSecondaryConnected || simulatedHardwareSecondary
    val isDualScreenActive = settings.isDualScreenModeActive(effectiveHardwareSecondary)
    val useHardwareDualScreen = isDualScreenActive && effectiveHardwareSecondary
    val useSplitDualScreen = isDualScreenActive && !effectiveHardwareSecondary

    BoxWithConstraints(
        modifier = modifier
            .background(Color.Transparent)
            .testTag("main_app_deck")
    ) {
        val adaptiveLayout = computeAdaptiveLayout(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            gridDensity = settings.gridDensity,
            hardwareSecondaryConnected = useHardwareDualScreen,
            splitSimulatorActive = useSplitDualScreen
        )

        val osAccent = LocalKoreOsTheme.current.accent
        val isAnyDualCompanionVisible = isDualScreenActive
        val topScreenModalHost = remember { TopScreenModalHostState() }
        val hasInlineModal = topScreenModalHost.hasActiveModals
        LaunchedEffect(hasInlineModal) {
            shellViewModel.updateInlineModalHostState(
                hasActiveModal = hasInlineModal,
                onDismissTop = { topScreenModalHost.dismissTopModal() }
            )
        }
        DisposableEffect(topScreenModalHost) {
            onDispose {
                shellViewModel.updateInlineModalHostState(false, null)
            }
        }

        val isShowingGameGrid = libraryState.selectedConsoleSlug != null ||
            libraryState.activeShelf != LibraryShelf.AllConsoles
        var libraryConsolePageInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }
        var androidAppsPageInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }

        LaunchedEffect(shellState.currentTab, isShowingGameGrid) {
            if (shellState.currentTab != KoreTab.LOCAL_LIBRARY || isShowingGameGrid) {
                libraryConsolePageInfo = null
            }
            if (shellState.currentTab != KoreTab.ANDROID_APPS) {
                androidAppsPageInfo = null
            }
        }

        val hasActiveDownloadsOrJobs = remember(
            libraryState.scrapeProgress.isScraping,
            cloudState.downloads,
            settingsState.apkDownloadState
        ) {
            libraryState.scrapeProgress.isScraping ||
                cloudState.downloads.any {
                    it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
                } ||
                settingsState.apkDownloadState is ApkUpdateDownloadState.Downloading
        }

        val edgeProgressState = remember(
            libraryState.isScanning,
            libraryState.scrapeProgress,
            cloudState.downloads,
            settingsState.updateCheckState,
            settingsState.apkDownloadState
        ) {
            PrimaryEdgeProgressResolver.resolve(
                isScanning = libraryState.isScanning,
                scrapeProgress = libraryState.scrapeProgress,
                downloads = cloudState.downloads,
                updateCheckState = settingsState.updateCheckState,
                apkDownloadState = settingsState.apkDownloadState
            )
        }

        val backdropArtAndTint = remember(
            shellState.currentTab,
            isShowingGameGrid,
            libraryState.highlightedGame,
            libraryState.highlightedConsoleSlug,
            libraryState.consoleOverrides,
            libraryState.allGames,
            cloudState.highlightedRom,
            raState.highlightedPlayedGame,
            osAccent
        ) {
            when (shellState.currentTab) {
                KoreTab.HOME -> {
                    val game = libraryState.highlightedGame
                        ?: libraryState.allGames
                            .filter { it.lastPlayedAt != null && !it.isHidden }
                            .maxByOrNull { it.lastPlayedAt ?: 0L }
                    val art = game?.boxartUrl ?: game?.titleScreenUrl
                    art to osAccent
                }
                KoreTab.LOCAL_LIBRARY -> {
                    if (isShowingGameGrid) {
                        val game = libraryState.highlightedGame
                        val slug = game?.consoleSlug ?: libraryState.selectedConsoleSlug
                        val tint = slug?.let {
                            ConsoleCatalog.findByFolderOrRommSlug(it)?.accentColorHex?.let(::consoleAccentColor)
                        } ?: osAccent
                        (game?.boxartUrl ?: game?.titleScreenUrl) to tint
                    } else {
                        val slug = libraryState.highlightedConsoleSlug
                        val cover = slug?.let { libraryState.consoleOverrides[it]?.customCoverUri }
                        val tint = slug?.let {
                            ConsoleCatalog.findByFolderOrRommSlug(it)?.accentColorHex?.let(::consoleAccentColor)
                        } ?: osAccent
                        cover to tint
                    }
                }
                KoreTab.CLOUD_LIBRARY -> {
                    cloudState.highlightedRom?.coverUrl to osAccent
                }
                KoreTab.RETRO_ACHIEVEMENTS -> {
                    raState.highlightedPlayedGame?.iconUrl to osAccent
                }
                KoreTab.ANDROID_APPS,
                KoreTab.DOWNLOADS,
                KoreTab.SETTINGS -> null to osAccent
            }
        }

        val showBottomPromptBar =
            shellState.activeInputMode == ShellInputMode.CONTROLLER &&
                shellState.areCornerPromptsVisible &&
                !shellState.isQuickSettingsBladeOpen &&
                !hasInlineModal &&
                settingsState.activeWhatsNewSplash == null &&
                !settingsState.onboardingState.isActive

        val mainContentBody: @Composable (Modifier) -> Unit = { contentModifier ->
            Column(
                modifier = contentModifier
            ) {
                val idleStageGridNav = remember { MutableSharedFlow<GridNavEvent>() }
                val stageGridNav = if (
                    hasInlineModal &&
                    shellState.currentTab != KoreTab.LOCAL_LIBRARY &&
                    !(shellState.currentTab == KoreTab.SETTINGS && shellState.showEmulatorManager)
                ) {
                    idleStageGridNav
                } else {
                    shellViewModel.gridNavEvents
                }

                // Zero pop-up status toast banners app-wide — actions surface inline feedback inside cards.
                AnimatedContent(
                    targetState = shellState.currentTab,
                    transitionSpec = {
                        if (settings.reduceMotion) {
                            fadeIn(animationSpec = tween(durationMillis = 0))
                                .togetherWith(fadeOut(animationSpec = tween(durationMillis = 0)))
                        } else {
                            val movingRight = targetState.ordinal >= initialState.ordinal
                            (
                                slideInHorizontally(
                                    animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth ->
                                        if (movingRight) fullWidth / 10 else -fullWidth / 10
                                    }
                                ) + fadeIn(animationSpec = tween(durationMillis = 160))
                                ).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth ->
                                        if (movingRight) -fullWidth / 10 else fullWidth / 10
                                    }
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            )
                        }
                    },
                    label = "kore_top_page_stage_slide",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { activeStageTab ->
                    when (activeStageTab) {
                        KoreTab.HOME -> HomeScreen(
                            uiState = libraryState,
                            showHiddenGames = settings.showHiddenGames,
                            showCloudPage = settings.showCloudPage,
                            hapticsEnabled = settings.focusHapticsEnabled,
                            uiSoundsEnabled = settings.uiSoundsEnabled,
                            isDualCompanionVisible = isAnyDualCompanionVisible,
                            adaptiveLayout = adaptiveLayout,
                            voiceSearchState = shellState.voiceSearchState,
                            hubState = homeHubState,
                            hubActions = homeHubActions,
                            raState = raState,
                            telemetry = settingsState.hardwareTelemetry,
                            gridNavEvents = stageGridNav,
                            pageShortcutEvents = shellViewModel.pageShortcutEvents,
                            focusSearchRequestTick = focusSearchRequestTick,
                            quickActionBarRequestTick = quickActionBarRequestTick,
                            externalSearchBarVisible = isHomeSearchBarVisible,
                            onSearchBarVisibleChanged = { isHomeSearchBarVisible = it },
                            onSearchQueryChanged = libraryViewModel::setSearchQuery,
                            onVoiceSearchClick = triggerVoiceSearch,
                            onSetTextEditing = shellViewModel::setSettingsTextEditing,
                            onGameFocused = focusGameCoordinated,
                            onHighlightedAndroidPackageChanged = shellViewModel::setHighlightedAndroidPackage,
                            onLaunchGame = launchGameCoordinated,
                            onToggleFavorite = { game -> libraryViewModel.toggleGameFavorite(game) },
                            onUnpinAndroidApp = { pkg ->
                                val appInfo = libraryState.installedApps.firstOrNull { it.packageName == pkg }
                                    ?: InstalledAppInfo(packageName = pkg, label = pkg)
                                libraryViewModel.toggleInstalledAndroidGame(appInfo, false)
                            },
                            onTogglePinAndroidApp = { appInfo, include ->
                                libraryViewModel.toggleInstalledAndroidGame(appInfo, include)
                            },
                            onOpenQuickActions = { game -> shellViewModel.openQuickActionSheet(game.id) },
                            onTriggerSurpriseMe = triggerSurpriseMeCoordinated,
                            onOpenCollectionsManager = shellViewModel::openCollectionsManager,
                            onScanLibrary = { libraryViewModel.scanLibrary(silent = false) },
                            onNavigateToLibrary = { selectTabCoordinated(KoreTab.LOCAL_LIBRARY) },
                            onNavigateToAndroid = {
                                libraryViewModel.ensureInstalledAppsLoaded()
                                selectTabCoordinated(KoreTab.ANDROID_APPS)
                            },
                            onNavigateToCloud = {
                                if (settings.showCloudPage) {
                                    selectTabCoordinated(KoreTab.CLOUD_LIBRARY)
                                }
                            },
                            onNavigateToTrophies = {
                                if (settings.showTrophiesPage) {
                                    selectTabCoordinated(KoreTab.RETRO_ACHIEVEMENTS)
                                }
                            },
                            onNavigateToStorageSettings = {
                                shellViewModel.selectSettingsCategory(SettingsCategory.STORAGE_ARTWORK)
                                selectTabCoordinated(KoreTab.SETTINGS)
                            },
                            onCornerOverlapChanged = shellViewModel::updateCornerCursorOverlap,
                            modifier = Modifier.fillMaxSize()
                        )

                        KoreTab.LOCAL_LIBRARY -> LocalLibraryScreen(
                            uiState = libraryState,
                            hasAllFilesAccess = settingsState.hasAllFilesAccess,
                            hapticsEnabled = settings.focusHapticsEnabled,
                            uiSoundsEnabled = settings.uiSoundsEnabled,
                            hideEmptyConsoles = settings.hideEmptyConsoles,
                            isRaConfigured = settings.showTrophiesPage && settings.isRaConfigured,
                            md5VerificationState = md5VerificationState,
                            isDualCompanionVisible = isAnyDualCompanionVisible,
                            adaptiveLayout = adaptiveLayout,
                            showAndroidPicker = shellState.dialogs.showAndroidPickerDialog,
                            consoleEmulatorDialogSlug = shellState.dialogs.consoleEmulatorDialogSlug,
                            quickActionGameId = shellState.dialogs.quickActionGameId,
                            editingGameId = shellState.dialogs.editingGameId,
                            showCollectionsManager = shellState.dialogs.showCollectionsManager,
                            surpriseMeGameId = shellState.dialogs.surpriseMeGameId,
                            customCoverPickerRequestSlug = shellState.dialogs.customCoverPickerRequestSlug,
                            storagePermissionRequestTick = shellState.dialogs.storagePermissionRequestTick,
                            voiceSearchState = shellState.voiceSearchState,
                            gridNavEvents = shellViewModel.gridNavEvents,
                            letterJumpEvents = shellViewModel.letterJumpEvents,
                            focusSearchRequestTick = focusSearchRequestTick,
                            quickActionBarRequestTick = quickActionBarRequestTick,
                            getScrollMemory = libraryViewModel::getScrollMemory,
                            saveScrollMemory = libraryViewModel::saveScrollMemory,
                            onSearchQueryChanged = libraryViewModel::setSearchQuery,
                            onVoiceSearchClick = triggerVoiceSearch,
                            onSortOrderChanged = libraryViewModel::setSortOrder,
                            onConsoleFocused = libraryViewModel::onConsoleHighlighted,
                            onOpenConsole = { slug ->
                                libraryViewModel.openConsoleFolder(slug) { game ->
                                    raViewModel.onLocalGameHighlighted(game, settings)
                                }
                            },
                            onSelectShelf = { shelf ->
                                libraryViewModel.selectShelf(shelf) { game ->
                                    raViewModel.onLocalGameHighlighted(game, settings)
                                }
                            },
                            onCloseConsole = {
                                libraryViewModel.closeConsoleFolder(raViewModel::clearLocalGamePreview)
                            },
                            onGameFocused = focusGameCoordinated,
                            onLaunchGame = launchGameCoordinated,
                            onToggleFavorite = { game -> libraryViewModel.toggleGameFavorite(game) },
                            onToggleHidden = { game ->
                                libraryViewModel.setGameHidden(game, !game.isHidden)
                            },
                            onRemoveFromContinuePlaying = libraryViewModel::removeFromContinuePlaying,
                            onOpenQuickActions = { game ->
                                shellViewModel.openQuickActionSheet(game.id)
                            },
                            onDismissQuickActions = shellViewModel::closeQuickActionSheet,
                            onOpenMetadataEditor = { game ->
                                raViewModel.clearMd5VerificationState()
                                shellViewModel.openGameMetadataEditor(game.id)
                            },
                            onDismissMetadataEditor = {
                                raViewModel.clearMd5VerificationState()
                                shellViewModel.closeGameMetadataEditor()
                            },
                            onSaveGameMetadata = libraryViewModel::saveGameMetadata,
                            onVerifyGameMd5 = { game ->
                                raViewModel.verifyGameByMd5(game, settings)
                            },
                            onToggleGameInCollection = libraryViewModel::toggleGameInCollection,
                            onBatchSetFavorite = libraryViewModel::batchSetFavorite,
                            onBatchSetHidden = libraryViewModel::batchSetHidden,
                            onBatchAddToCollection = libraryViewModel::batchAddToCollection,
                            onOpenCollectionsManager = shellViewModel::openCollectionsManager,
                            onDismissCollectionsManager = shellViewModel::closeCollectionsManager,
                            onCreateCollection = libraryViewModel::createCollection,
                            onRenameCollection = libraryViewModel::renameCollection,
                            onDeleteCollection = libraryViewModel::deleteCollection,
                            onToggleHideEmptyConsoles = {
                                settingsViewModel.setHideEmptyConsoles(!settings.hideEmptyConsoles)
                            },
                            onTriggerSurpriseMe = triggerSurpriseMeCoordinated,
                            onDismissSurpriseMe = shellViewModel::closeSurpriseMeDialog,
                            onDismissPendingPrompt = libraryViewModel::dismissPendingLibraryChangePrompt,
                            onInstallDetectedApk = { apkPath ->
                                libraryViewModel.dismissPendingLibraryChangePrompt()
                                runCatching {
                                    val intent = GitHubUpdateClient.createInstallApkIntent(
                                        context = context,
                                        apkFile = File(apkPath)
                                    )
                                    context.startActivity(intent)
                                }
                            },
                            onScrapeSingleGame = libraryViewModel::scrapeSingleGame,
                            onScrapeConsoleOrAll = { slug ->
                                libraryViewModel.scrapeAllGames(onlyMissing = true, consoleSlugFilter = slug)
                            },
                            onCancelScrape = libraryViewModel::cancelActiveScrape,
                            onScanFolders = { libraryViewModel.scanLibrary(silent = false) },
                            onGenerateSlugFolders = {
                                libraryViewModel.createFullWorkspace(
                                    onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                )
                            },
                            onToggleAndroidApp = libraryViewModel::toggleInstalledAndroidGame,
                            onSetCustomConsoleCover = libraryViewModel::setCustomConsoleCover,
                            onAssignConsoleEmulator = libraryViewModel::assignConsoleEmulator,
                            onAssignGameEmulator = { game, assignment, launchImmediately ->
                                libraryViewModel.assignGameEmulator(
                                    game = game,
                                    assignment = assignment,
                                    launchImmediately = launchImmediately,
                                    currentSettings = settings,
                                    onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                )
                            },
                            onDismissMissingEmulator = libraryViewModel::dismissMissingEmulatorPrompt,
                            onOpenAndroidPicker = { selectTabCoordinated(KoreTab.ANDROID_APPS) },
                            onDismissAndroidPicker = shellViewModel::closeAndroidPickerDialog,
                            onOpenConsoleEmulatorDialog = shellViewModel::openConsoleEmulatorDialog,
                            onDismissConsoleEmulatorDialog = shellViewModel::closeConsoleEmulatorDialog,
                            onConsumeCustomCoverPickerRequest = shellViewModel::consumeCustomCoverPickerRequest,
                            onNavigateToSettings = { selectTabCoordinated(KoreTab.SETTINGS) },
                            onRefreshStoragePermission = refreshPermissionsAndStatus,
                            onConsolePageInfoChanged = { current1Based, total ->
                                libraryConsolePageInfo = if (total > 1) current1Based to total else null
                            },
                            onCornerOverlapChanged = shellViewModel::updateCornerCursorOverlap,
                            onSetTextEditing = shellViewModel::setSettingsTextEditing,
                            onInlineModalChanged = { open ->
                                shellViewModel.updateInlineModalHostState(
                                    hasActiveModal = open || topScreenModalHost.hasActiveModals,
                                    onDismissTop = { topScreenModalHost.dismissTopModal() }
                                )
                            },
                            isDualScreenActive = isDualScreenActive,
                            onConfirmRetroArchCore = libraryViewModel::confirmRetroArchCoreInstalled,
                            onRevokeConfirmedCore = libraryViewModel::revokeConfirmedRetroArchCore,
                            onRescanEmulators = { libraryViewModel.rescanEmulators(silent = false, respectCooldown = false) },
                            onExternalInstallAction = libraryViewModel::markExternalEmulatorActionLaunched,
                            modifier = Modifier.fillMaxSize()
                        )

                        KoreTab.ANDROID_APPS -> AndroidAppsScreen(
                            installedApps = libraryState.installedApps,
                            pinnedGames = libraryState.allGames,
                            hiddenPackages = settings.hiddenAndroidPackages,
                            inlineFeedback = settingsState.inlineFeedback["android_apps"],
                            hapticsEnabled = settings.focusHapticsEnabled,
                            uiSoundsEnabled = settings.uiSoundsEnabled,
                            adaptiveLayout = adaptiveLayout,
                            gridNavEvents = stageGridNav,
                            letterJumpEvents = shellViewModel.letterJumpEvents,
                            pageShortcutEvents = shellViewModel.pageShortcutEvents,
                            focusSearchRequestTick = focusSearchRequestTick,
                            quickActionBarRequestTick = quickActionBarRequestTick,
                            onEnsureAppsLoaded = libraryViewModel::ensureInstalledAppsLoaded,
                            onSetTextEditing = shellViewModel::setSettingsTextEditing,
                            onHighlightedPackageChanged = shellViewModel::setHighlightedAndroidPackage,
                            onLaunchPinnedGame = launchGameCoordinated,
                            onLaunchUnpinnedApp = { app ->
                                shellViewModel.launchInstalledAppFromDrawer(
                                    app = app,
                                    persistentSecondaryOverlay = settings.persistentSecondaryOverlay,
                                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                )
                            },
                            onTogglePinToHome = libraryViewModel::toggleInstalledAndroidGame,
                            onToggleHiddenPackage = settingsViewModel::setAndroidPackageHidden,
                            onOpenSystemSettings = {
                                runCatching {
                                    context.startActivity(
                                        shellViewModel.permissionsManager.createSystemSettingsIntent()
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onSwitchDefaultHome = {
                                runCatching {
                                    context.startActivity(
                                        shellViewModel.permissionsManager.createSwitchHomeLauncherIntent()
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onPageInfoChanged = { current1Based, total ->
                                androidAppsPageInfo = if (total > 1) current1Based to total else null
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        KoreTab.CLOUD_LIBRARY -> CloudLibraryScreen(
                            isRommConfigured = settings.isRommConfigured,
                            rommServerUrl = settings.rommBaseUrl,
                            rommUsername = settings.rommUsername,
                            rommAuthMode = settings.rommAuthMode,
                            platforms = cloudState.platforms,
                            selectedPlatform = cloudState.selectedPlatform,
                            cloudRoms = cloudState.roms,
                            localGames = libraryState.allGames,
                            downloads = cloudState.downloads,
                            isLoading = cloudState.isLoading,
                            errorMessage = cloudState.errorMessage,
                            hapticsEnabled = settings.focusHapticsEnabled,
                            uiSoundsEnabled = settings.uiSoundsEnabled,
                            isTextEditing = isSettingsTextEditing,
                            isDualCompanionVisible = isAnyDualCompanionVisible,
                            highlightedPlatformId = cloudState.highlightedPlatform?.id,
                            highlightedRomId = cloudState.highlightedRom?.id,
                            adaptiveLayout = adaptiveLayout,
                            gridNavEvents = stageGridNav,
                            pageShortcutEvents = shellViewModel.pageShortcutEvents,
                            focusSearchRequestTick = focusSearchRequestTick,
                            quickActionBarRequestTick = quickActionBarRequestTick,
                            onSetTextEditing = shellViewModel::setSettingsTextEditing,
                            onLogin = cloudViewModel::login,
                            onSignOut = cloudViewModel::signOut,
                            onPlatformFocused = cloudViewModel::onPlatformHighlighted,
                            onRomFocused = { rom -> cloudViewModel.onRomHighlighted(rom, settings) },
                            onRefreshPlatforms = { cloudViewModel.refreshPlatforms(settingsSnapshot = settings) },
                            onOpenPlatform = { platform -> cloudViewModel.openPlatform(platform, settings) },
                            onClosePlatform = cloudViewModel::closePlatform,
                            onDownloadRom = { rom ->
                                cloudViewModel.downloadRom(
                                    rom = rom,
                                    currentSettings = settings,
                                    onDownloaded = libraryViewModel::indexDownloadedRom
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        KoreTab.RETRO_ACHIEVEMENTS -> RetroAchievementsScreen(
                            isConfigured = settings.isRaConfigured,
                            raUsername = settings.raUsername,
                            profile = raState.profile,
                            isLoading = raState.isLoading,
                            errorMessage = raState.errorMessage,
                            uiSoundsEnabled = settings.uiSoundsEnabled,
                            isTextEditing = isSettingsTextEditing,
                            isDualCompanionVisible = isAnyDualCompanionVisible,
                            highlightedGameId = raState.highlightedPlayedGame?.gameId,
                            hapticsEnabled = settings.focusHapticsEnabled,
                            adaptiveLayout = adaptiveLayout,
                            gridNavEvents = stageGridNav,
                            pageShortcutEvents = shellViewModel.pageShortcutEvents,
                            focusSearchRequestTick = focusSearchRequestTick,
                            quickActionBarRequestTick = quickActionBarRequestTick,
                            onSetTextEditing = shellViewModel::setSettingsTextEditing,
                            onLogin = raViewModel::saveAndSync,
                            onSignOut = raViewModel::signOut,
                            onPlayedGameFocused = { played ->
                                raViewModel.onPlayedGameHighlighted(played, settings)
                            },
                            onRefresh = {
                                raViewModel.refreshProfile(
                                    settingsSnapshot = settings,
                                    highlightedLocalGame = libraryState.highlightedGame
                                )
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        KoreTab.DOWNLOADS -> DownloadsScreen(
                            downloads = cloudState.downloads,
                            localGames = libraryState.allGames,
                            scrapeProgress = libraryState.scrapeProgress,
                            updateCheckState = settingsState.updateCheckState,
                            apkDownloadState = settingsState.apkDownloadState,
                            inlineFeedback = settingsState.inlineFeedback,
                            isRommConfigured = settings.isRommConfigured,
                            showCloudPage = settings.showCloudPage,
                            freeStorageBytes = settingsState.hardwareTelemetry.storageFreeBytes,
                            hapticsEnabled = settings.focusHapticsEnabled,
                            uiSoundsEnabled = settings.uiSoundsEnabled,
                            adaptiveLayout = adaptiveLayout,
                            gridNavEvents = stageGridNav,
                            pageShortcutEvents = shellViewModel.pageShortcutEvents,
                            quickActionBarRequestTick = quickActionBarRequestTick,
                            onCancelDownload = cloudViewModel::cancelDownload,
                            onRetryDownload = { task ->
                                cloudViewModel.retryDownload(
                                    romId = task.romId,
                                    currentSettings = settings,
                                    onDownloaded = libraryViewModel::indexDownloadedRom
                                )
                            },
                            onClearFinishedDownloads = cloudViewModel::clearFinishedDownloads,
                            onLaunchGame = launchGameCoordinated,
                            onOpenCloudPage = {
                                if (settings.showCloudPage) {
                                    selectTabCoordinated(KoreTab.CLOUD_LIBRARY)
                                }
                            },
                            onScrapeMissing = { libraryViewModel.scrapeAllGames(onlyMissing = true) },
                            onRescrapeAll = { libraryViewModel.scrapeAllGames(onlyMissing = false) },
                            onCancelScrape = libraryViewModel::cancelActiveScrape,
                            onCheckUpdates = {
                                if (settings.isGitHubUpdatesConfigured) {
                                    settingsViewModel.checkForGitHubUpdates(manual = true)
                                } else {
                                    shellViewModel.selectSettingsCategory(SettingsCategory.UPDATES_ABOUT)
                                    selectTabCoordinated(KoreTab.SETTINGS)
                                }
                            },
                            onOpenUpdateDialog = settingsViewModel::openUpdateDialog,
                            onCancelApkUpdate = settingsViewModel::cancelApkUpdateDownload,
                            modifier = Modifier.fillMaxSize()
                        )

                        KoreTab.SETTINGS -> {
                            if (shellState.showEmulatorManager) {
                                EmulatorManagerScreen(
                                    allGames = libraryState.allGames,
                                    consoleOverrides = libraryState.consoleOverrides,
                                    inventory = libraryState.emulatorInventory,
                                    isScanningEmulators = libraryState.isScanningEmulators,
                                    focusedConsoleSlug = shellState.focusedEmulatorManagerSlug,
                                    activeFilter = shellState.emulatorManagerFilter,
                                    shortcutEvent = shellState.emulatorManagerShortcutEvent,
                                    isDualScreenModeActive = isDualScreenActive,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    adaptiveLayout = adaptiveLayout,
                                    onFocusedConsoleChanged = shellViewModel::setFocusedEmulatorManagerSlug,
                                    onFilterSelected = shellViewModel::setEmulatorManagerFilter,
                                    onConsumeShortcut = shellViewModel::consumeEmulatorManagerShortcut,
                                    onRescanNow = { libraryViewModel.rescanEmulators(silent = false, respectCooldown = false) },
                                    onAssignConsoleEmulator = libraryViewModel::assignConsoleEmulator,
                                    onResetConsoleToAuto = libraryViewModel::resetConsoleEmulatorToAuto,
                                    onSetSecondScreenPolicy = libraryViewModel::setConsoleSecondScreenPolicy,
                                    onCycleSecondScreenPolicy = libraryViewModel::cycleConsoleSecondScreenPolicy,
                                    onAssignGameEmulator = { game, assignment ->
                                        libraryViewModel.assignGameEmulator(
                                            game = game,
                                            assignment = assignment,
                                            launchImmediately = false,
                                            currentSettings = settings,
                                            onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                                            isDualScreenActive = isDualScreenActive
                                        )
                                    },
                                    onResetGameToAuto = libraryViewModel::resetGameEmulatorToAuto,
                                    onResetAllOverrides = libraryViewModel::resetAllEmulatorOverrides,
                                    onExportConfigJson = libraryViewModel::exportEmulatorConfigJson,
                                    onImportConfigJson = libraryViewModel::importEmulatorConfigJson,
                                    onClose = shellViewModel::closeEmulatorManager,
                                    packSnapshot = libraryState.obtainiumPack,
                                    isRefreshingObtainiumPack = libraryState.isRefreshingObtainiumPack,
                                    onRefreshObtainiumPack = { libraryViewModel.refreshObtainiumPack(force = true) },
                                    onConfirmRetroArchCore = libraryViewModel::confirmRetroArchCoreInstalled,
                                    onRevokeConfirmedCore = libraryViewModel::revokeConfirmedRetroArchCore,
                                    onClearConfirmedCores = libraryViewModel::clearAllConfirmedRetroArchCores,
                                    onExternalInstallAction = libraryViewModel::markExternalEmulatorActionLaunched,
                                    uiSoundsEnabled = settings.uiSoundsEnabled,
                                    gridNavEvents = shellViewModel.gridNavEvents,
                                    letterJumpEvents = shellViewModel.letterJumpEvents,
                                    onSetTextEditing = shellViewModel::setSettingsTextEditing,
                                    onRegisterSubZoneBackHandler = shellViewModel::updateEmulatorManagerBackHandler,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val emuCount = libraryState.emulatorInventory.installedStandalone.size +
                                    libraryState.emulatorInventory.installedRetroArch.size
                                val manualCount = libraryState.consoleOverrides.values.count {
                                    it.hasManualEmulatorOverride
                                } + libraryState.allGames.count {
                                    !it.isAndroidApp && it.hasManualEmulatorOverride
                                }
                                SettingsScreen(
                                    uiState = settingsState,
                                    activeCategory = shellState.activeSettingsCategory,
                                    focusZone = shellState.settingsFocusZone,
                                    isDualScreenModeActive = isDualScreenActive,
                                    permissionsManager = shellViewModel.permissionsManager,
                                    scrapeProgress = libraryState.scrapeProgress,
                                    adaptiveLayout = adaptiveLayout,
                                    onSelectCategory = shellViewModel::selectSettingsCategory,
                                    onFocusZoneChanged = shellViewModel::setSettingsFocusZone,
                                    onSetPerPageThemesEnabled = settingsViewModel::setPerPageThemesEnabled,
                                    onSetOsThemeAccent = settingsViewModel::setOsThemeAccent,
                                    onSetAtmosphericBackdropEnabled = settingsViewModel::setAtmosphericBackdropEnabled,
                                    onSetConsoleBackdropStyle = settingsViewModel::setConsoleBackdropStyle,
                                    onSetReduceMotion = settingsViewModel::setReduceMotion,
                                    onSetImmersiveMode = settingsViewModel::setImmersiveMode,
                                    onSetDisplayMode = settingsViewModel::setDisplayMode,
                                    onSetSwapPrimaryAndSecondaryScreens = settingsViewModel::setSwapPrimaryAndSecondaryScreens,
                                    onSetAppRefreshRate = settingsViewModel::setAppRefreshRate,
                                    onSetGridDensity = settingsViewModel::setGridDensity,
                                    onSetShowHiddenGames = settingsViewModel::setShowHiddenGames,
                                    onSetShowAppsPage = settingsViewModel::setShowAppsPage,
                                    onSetShowCloudPage = settingsViewModel::setShowCloudPage,
                                    onSetShowTrophiesPage = settingsViewModel::setShowTrophiesPage,
                                    onSetShowDownloadsPage = settingsViewModel::setShowDownloadsPage,
                                    onSetCompanionOledDimSeconds = settingsViewModel::setCompanionOledDimSeconds,
                                    onSetButtonLayout = settingsViewModel::setButtonLayout,
                                    onSetSwapPhysicalAbSignals = settingsViewModel::setSwapPhysicalAbSignals,
                                    onSetFocusHaptics = settingsViewModel::setFocusHaptics,
                                    onSetUiSoundsEnabled = settingsViewModel::setUiSoundsEnabled,
                                    onSetConsoleSoundPack = settingsViewModel::setConsoleSoundPack,
                                    onSetSmoothRepeatScroll = settingsViewModel::setSmoothRepeatScroll,
                                    onSetAnalogDeadzone = settingsViewModel::setAnalogDeadzone,
                                    onSetPersistentSecondaryOverlay = settingsViewModel::setPersistentSecondaryOverlay,
                                    onSetAutoGamingDnd = settingsViewModel::setAutoGamingDnd,
                                    onSetShowCompanionTicker = settingsViewModel::setShowCompanionTicker,
                                    onSaveWorkspaceAndScan = { root, useCustomRoms, customRoms, useCustomMedia, customMedia, useSecondaryRoms, secondaryRoms ->
                                        libraryViewModel.saveWorkspaceAndScan(
                                            workspaceRootPath = root,
                                            useCustomRomsPath = useCustomRoms,
                                            customRomsPath = customRoms,
                                            useCustomMediaPath = useCustomMedia,
                                            customMediaPath = customMedia,
                                            useSecondaryRomsPath = useSecondaryRoms,
                                            secondaryRomsPath = secondaryRoms,
                                            onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                        )
                                    },
                                    onCreateFullWorkspace = { root, useCustomRoms, customRoms, useCustomMedia, customMedia ->
                                        libraryViewModel.createFullWorkspace(
                                            workspaceRootPath = root,
                                            useCustomRomsPath = useCustomRoms,
                                            customRomsPath = customRoms,
                                            useCustomMediaPath = useCustomMedia,
                                            customMediaPath = customMedia,
                                            onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                        )
                                    },
                                    onCreateEsdeRomFolders = { romsPath ->
                                        libraryViewModel.createEsdeRomFolders(
                                            explicitRomsPath = romsPath,
                                            onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                        )
                                    },
                                    onCreateEsdeMediaFolders = { mediaPath ->
                                        libraryViewModel.createEsdeMediaFolders(
                                            explicitMediaPath = mediaPath,
                                            onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                        )
                                    },
                                    onScrapeMissing = { libraryViewModel.scrapeAllGames(onlyMissing = true) },
                                    onRescrapeAll = { libraryViewModel.scrapeAllGames(onlyMissing = false) },
                                    onCancelScrape = libraryViewModel::cancelActiveScrape,
                                    onExportFullBackup = settingsViewModel::exportFullBackup,
                                    onPrepareFullBackupRestore = settingsViewModel::prepareFullBackupRestore,
                                    onConfirmFullBackupRestore = {
                                        settingsViewModel.confirmFullBackupRestore(
                                            onRestored = { libraryViewModel.rescanEmulators(silent = true) }
                                        )
                                    },
                                    onCancelFullBackupRestore = settingsViewModel::cancelFullBackupRestore,
                                    onExportEmulatorConfig = libraryViewModel::exportEmulatorConfigJson,
                                    onImportEmulatorConfig = libraryViewModel::importEmulatorConfigJson,
                                    onClearImageCache = settingsViewModel::clearImageCache,
                                    onClearUpdateApks = settingsViewModel::clearUpdateApks,
                                    onScanForUpdates = settingsViewModel::scanForGitHubUpdatesManually,
                                    onStartUpdateDownload = settingsViewModel::downloadApkUpdate,
                                    onCancelUpdateDownload = settingsViewModel::cancelApkUpdateDownload,
                                    onPrepareUpdateInstall = settingsViewModel::cachePendingWhatsNewForRelease,
                                    onSetIncludePreReleases = settingsViewModel::setIncludePreReleases,
                                    onSetAutoCheckUpdates = settingsViewModel::setAutoCheckUpdates,
                                    onRerunSetupWizard = {
                                        settingsViewModel.openOnboardingWizard(isRerunFromSettings = true)
                                    },
                                    onClearCredentials = {
                                        settingsViewModel.clearSavedCredentials {
                                            cloudViewModel.clearSession()
                                            raViewModel.clearSession()
                                        }
                                    },
                                    onRefreshStoragePermission = refreshPermissionsAndStatus,
                                    installedEmulatorCount = emuCount,
                                    detectedRetroArchCoreCount = libraryState.emulatorInventory.detectedCores.size,
                                    manualOverrideCount = manualCount,
                                    isScanningEmulators = libraryState.isScanningEmulators,
                                    onOpenEmulatorManager = { shellViewModel.openEmulatorManager() },
                                    onRescanEmulatorsNow = { libraryViewModel.rescanEmulators(silent = false) },
                                    isSettingsTextEditing = isSettingsTextEditing,
                                    settingsNavEvents = shellViewModel.settingsNavEvents,
                                    onSetSettingsTextEditing = shellViewModel::setSettingsTextEditing,
                                    onFocusedSettingRowChanged = settingsViewModel::setFocusedSettingRowId,
                                    onToggleControllerTestCapturing = settingsViewModel::setControllerTestCapturing,
                                    onCornerOverlapChanged = shellViewModel::updateCornerCursorOverlap,
                                    gameCompanionStudioContent = {
                                        if (gameCompanionViewModel != null) {
                                            GameCompanionSettingsCard(
                                                settings = settings,
                                                permissionState = settingsState.permissionState,
                                                permissionsManager = shellViewModel.permissionsManager,
                                                allGames = libraryState.allGames,
                                                companionState = gameCompanionState,
                                                activeCategory = shellState.activeCompanionSettingsCategory,
                                                onSelectCategory = shellViewModel::selectCompanionSettingsCategory,
                                                onSetTextEditing = shellViewModel::setSettingsTextEditing,
                                                inlineFeedback = settingsState.inlineFeedback["game_companion"],
                                                onSetPersistentOverlay = settingsViewModel::setPersistentSecondaryOverlay,
                                                onSelectStudioGame = gameCompanionViewModel::selectStudioGame,
                                                onToggleWidget = gameCompanionViewModel::toggleWidget,
                                                onMoveWidget = gameCompanionViewModel::moveWidget,
                                                onCopyLayout = gameCompanionViewModel::copyLayoutFromGame,
                                                onResetGameToHomeOnly = gameCompanionViewModel::resetGameToHomeOnly,
                                                onOpenLivePreview = { previewGame ->
                                                    raViewModel.onLocalGameHighlighted(previewGame, settings)
                                                    gameCompanionViewModel.openLivePreview(previewGame)
                                                },
                                                onUpdateGlobalTweaks = gameCompanionViewModel::updateGlobalTweaks,
                                                onApplyPlaystylePreset = gameCompanionViewModel::applyPlaystylePreset,
                                                onResetTweaksCategory = { cat ->
                                                    gameCompanionViewModel.resetTweaksCategory(cat)
                                                },
                                                onUpdateShortcutsConfig = gameCompanionViewModel::updateShortcutsConfig,
                                                onStartShortcutCapture = gameCompanionViewModel::startShortcutCapture,
                                                onCancelShortcutCapture = gameCompanionViewModel::cancelShortcutCapture,
                                                onFeedCapturedToken = { token ->
                                                    gameCompanionViewModel.feedCapturedInputToken(token)
                                                },
                                                onCommitCapturedShortcut = gameCompanionViewModel::commitCapturedShortcut,
                                                onSaveConflictingShortcutAnyway = gameCompanionViewModel::saveConflictingShortcutAnyway,
                                                onDismissShortcutConflict = gameCompanionViewModel::dismissShortcutConflict,
                                                onClearShortcutBinding = gameCompanionViewModel::clearShortcutBinding
                                            )
                                        }
                                    },
                                    homeHubSettingsContent = {
                                        HomeHubSettingsCard(
                                            hubState = homeHubState,
                                            onApplyPreset = homeHubActions.onApplyPreset,
                                            onSetTransparentCards = { enabled ->
                                                homeHubViewModel?.setTransparentCards(enabled)
                                            },
                                            onCustomizeHomeNow = {
                                                homeHubActions.onSetEditMode(true)
                                                selectTabCoordinated(KoreTab.HOME)
                                            },
                                            onResetHomeToDefault = homeHubActions.onResetToDefault
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        val insets = if (applySafeDrawingInsets) {
            if (settings.immersiveMode) WindowInsets.displayCutout else WindowInsets.safeDrawing
        } else {
            WindowInsets(0, 0, 0, 0)
        }

        val (dynamicLegendHints, dynamicConfirmLabel, dynamicBackLabel) = remember(
            shellState.currentTab,
            shellState.showEmulatorManager,
            shellState.settingsFocusZone,
            shellState.activeSettingsCategory,
            libraryState.selectedConsoleSlug,
            libraryState.activeShelf,
            cloudState.selectedPlatform,
            settings.isRommConfigured,
            settings.isRaConfigured,
            isDualScreenActive
        ) {
            val isInGameGrid = libraryState.selectedConsoleSlug != null ||
                libraryState.activeShelf != LibraryShelf.AllConsoles
            val swapHint = if (isDualScreenActive) " / Hold Swap" else ""
            when (shellState.currentTab) {
                KoreTab.HOME -> Triple(
                    listOf(
                        DynamicLegendHint("L2/R2", "Pages"),
                        DynamicLegendHint("Y", "Search / Hold Fav"),
                        DynamicLegendHint("X", "Collections$swapHint"),
                        DynamicLegendHint("START", "Blade / Hold Menu"),
                        DynamicLegendHint("SELECT", "Random")
                    ),
                    "Launch",
                    null
                )

                KoreTab.LOCAL_LIBRARY -> if (isInGameGrid) {
                    Triple(
                        listOf(
                            DynamicLegendHint("L1/R1", "A–Z"),
                            DynamicLegendHint("L2/R2", "Pages"),
                            DynamicLegendHint("Y", "Search / Hold Fav"),
                            DynamicLegendHint("X", "Sort$swapHint"),
                            DynamicLegendHint("START", "Blade / Hold Menu"),
                            DynamicLegendHint("SELECT", "Random")
                        ),
                        "Launch",
                        "Consoles"
                    )
                } else {
                    Triple(
                        listOf(
                            DynamicLegendHint("L1/R1", "Page"),
                            DynamicLegendHint("L2/R2", "Pages"),
                            DynamicLegendHint("Y", "Search"),
                            DynamicLegendHint("X", "Scan$swapHint"),
                            DynamicLegendHint("START", "Blade"),
                            DynamicLegendHint("SELECT", "Random")
                        ),
                        "Open",
                        null
                    )
                }

                KoreTab.ANDROID_APPS -> Triple(
                    listOf(
                        DynamicLegendHint("L1/R1", "Filter"),
                        DynamicLegendHint("L2/R2", "Pages"),
                        DynamicLegendHint("Y", "Search / Hold Pin"),
                        DynamicLegendHint("X", "Hide$swapHint"),
                        DynamicLegendHint("START", "Blade / Hold Filter")
                    ),
                    "Launch",
                    null
                )

                KoreTab.CLOUD_LIBRARY -> Triple(
                    if (settings.isRommConfigured) {
                        listOf(
                            DynamicLegendHint("L2/R2", "Pages"),
                            DynamicLegendHint("X", "Sync$swapHint"),
                            DynamicLegendHint("START", "Blade")
                        )
                    } else {
                        listOf(
                            DynamicLegendHint("L2/R2", "Pages"),
                            DynamicLegendHint("START", "Blade")
                        )
                    },
                    if (settings.isRommConfigured) "Select" else "Edit / Sign In",
                    if (cloudState.selectedPlatform != null) "Platforms" else null
                )

                KoreTab.RETRO_ACHIEVEMENTS -> Triple(
                    if (settings.isRaConfigured) {
                        listOf(
                            DynamicLegendHint("L2/R2", "Pages"),
                            DynamicLegendHint("X", "Sync$swapHint"),
                            DynamicLegendHint("START", "Blade")
                        )
                    } else {
                        listOf(
                            DynamicLegendHint("L2/R2", "Pages"),
                            DynamicLegendHint("START", "Blade")
                        )
                    },
                    if (settings.isRaConfigured) null else "Edit / Sign In",
                    null
                )

                KoreTab.DOWNLOADS -> Triple(
                    listOf(
                        DynamicLegendHint("L2/R2", "Pages"),
                        DynamicLegendHint("X", "Clear Done$swapHint"),
                        DynamicLegendHint("START", "Blade / Hold Scrape")
                    ),
                    "Select",
                    null
                )

                KoreTab.SETTINGS -> when {
                    shellState.showEmulatorManager -> Triple(
                        listOf(
                            DynamicLegendHint("L1/R1", "Filter"),
                            DynamicLegendHint("X", "Reset$swapHint"),
                            DynamicLegendHint("Hold Y", if (isDualScreenActive) "2nd Screen" else "Inspector"),
                            DynamicLegendHint("START", "Blade / Hold Tools")
                        ),
                        "Pick Core",
                        "Settings"
                    )
                    shellState.settingsFocusZone == SettingsFocusZone.CATEGORY_CONTENT -> Triple(
                        buildList {
                            add(DynamicLegendHint("START", "Blade"))
                            add(DynamicLegendHint("L2/R2", "Pages"))
                            if (shellState.activeSettingsCategory == SettingsCategory.GAME_COMPANION) {
                                add(DynamicLegendHint("L1/R1", "Sub-Tabs"))
                            } else {
                                add(DynamicLegendHint("L1/R1", "Categories"))
                            }
                        },
                        "Toggle / Edit",
                        "Categories"
                    )
                    else -> Triple(
                        listOf(
                            DynamicLegendHint("START", "Blade"),
                            DynamicLegendHint("L2/R2", "Pages"),
                            DynamicLegendHint("L1/R1", "Categories")
                        ),
                        "Enter Pane",
                        null
                    )
                }
            }
        }

        LaunchedEffect(Unit) {
            shellViewModel.onLandscapeEntered(settings.landscapeTopBarMode)
            shellViewModel.onUserActivityForCornerPrompts()
        }

        CompositionLocalProvider(
            LocalTopScreenModalHost provides topScreenModalHost,
            LocalNavDirectionImpulse provides navDirectionImpulse
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(insets)
                    .pointerInput(settings.landscapeTopBarMode) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val anyTouchActivity = event.changes.any { change ->
                                    (change.pressed && !change.previousPressed) ||
                                        (change.pressed && change.position != change.previousPosition)
                                }
                                if (anyTouchActivity) {
                                    shellViewModel.onPrimaryScreenTouched(settings.landscapeTopBarMode)
                                    shellViewModel.onUserActivityForCornerPrompts()
                                }
                            }
                        }
                    }
            ) {
                KoreAtmosphericBackdrop(
                    artModel = backdropArtAndTint.first,
                    tintColor = backdropArtAndTint.second,
                    enabled = settings.atmosphericBackdropEnabled,
                    reduceMotion = settings.reduceMotion,
                    backdropStyle = settings.consoleBackdropStyle,
                    modifier = Modifier.fillMaxSize()
                )

                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    val selectedCloudPlatform = cloudState.selectedPlatform
                    val activeLibraryConsoleHeader: Triple<String, Color, () -> Unit>? = remember(
                        shellState.currentTab,
                        isShowingGameGrid,
                        libraryState.selectedConsoleSlug,
                        libraryState.activeShelf,
                        libraryState.collections,
                        selectedCloudPlatform,
                        osAccent
                    ) {
                        when {
                            shellState.currentTab == KoreTab.LOCAL_LIBRARY && isShowingGameGrid -> {
                                val slug = libraryState.selectedConsoleSlug
                                val system = slug?.let { ConsoleCatalog.getBySlug(it) }
                                val title = when {
                                    system != null -> system.displayName
                                    slug != null -> slug.uppercase()
                                    libraryState.activeShelf is LibraryShelf.Favorites -> "Favorites"
                                    libraryState.activeShelf is LibraryShelf.ContinuePlaying -> "Continue Playing"
                                    libraryState.activeShelf is LibraryShelf.CustomCollection -> {
                                        val cid = (libraryState.activeShelf as LibraryShelf.CustomCollection).collectionId
                                        libraryState.collections.firstOrNull { it.id == cid }?.name ?: "Collection"
                                    }
                                    else -> "Games"
                                }
                                val accent = when {
                                    system != null -> consoleAccentColor(system.accentColorHex)
                                    else -> osAccent
                                }
                                Triple(title, accent) {
                                    libraryViewModel.closeConsoleFolder(raViewModel::clearLocalGamePreview)
                                }
                            }
                            shellState.currentTab == KoreTab.CLOUD_LIBRARY && selectedCloudPlatform != null -> {
                                Triple(selectedCloudPlatform.name, osAccent) { cloudViewModel.closePlatform() }
                            }
                            else -> null
                        }
                    }

                    val topBarLeadingActions: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? =
                        if (shellState.currentTab == KoreTab.HOME) {
                            {
                                HomeTopBarActions(
                                    isSearchVisible = isHomeSearchBarVisible,
                                    hasSearchQuery = libraryState.searchQuery.isNotBlank(),
                                    isEditMode = homeHubState.isEditMode,
                                    onToggleSearch = {
                                        if (isHomeSearchBarVisible || libraryState.searchQuery.isNotBlank()) {
                                            isHomeSearchBarVisible = false
                                            libraryViewModel.setSearchQuery("")
                                            shellViewModel.setSettingsTextEditing(false)
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        } else {
                                            isHomeSearchBarVisible = true
                                            shellViewModel.setSettingsTextEditing(true)
                                        }
                                    },
                                    onToggleEditMode = homeHubActions.onToggleEditMode
                                )
                            }
                        } else if (activeLibraryConsoleHeader != null) {
                            val (consoleTitle, consoleAccent, onBackAction) = activeLibraryConsoleHeader
                            val backTag = if (shellState.currentTab == KoreTab.CLOUD_LIBRARY) {
                                "cloud_back_button"
                            } else {
                                "back_to_consoles_button"
                            }
                            {
                                TopBarConsoleTitle(
                                    title = consoleTitle,
                                    accent = consoleAccent,
                                    backButtonTestTag = backTag,
                                    onBack = onBackAction
                                )
                            }
                        } else {
                            null
                        }

                    KoreUnifiedSlimTopBar(
                        tabs = shellState.tabs,
                        currentTab = shellState.currentTab,
                        inputMode = shellState.activeInputMode,
                        pageBadgeText = null,
                        showSingleScreenUtilities = !isAnyDualCompanionVisible,
                        deviceQuickStatus = shellState.deviceQuickStatus,
                        batteryPercent = settingsState.hardwareTelemetry.batteryPercent,
                        isBatteryCharging = settingsState.hardwareTelemetry.isCharging,
                        buttonLayout = settings.buttonLayout,
                        onSelectTab = selectTabCoordinated,
                        hasActiveDownloadsOrJobs = hasActiveDownloadsOrJobs,
                        leadingActions = topBarLeadingActions
                    )
                    mainContentBody(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                FloatingCornerPromptsOverlay(
                    visible = showBottomPromptBar,
                    overlapBottomLeft = shellState.cornerCursorOverlap.bottomLeft,
                    overlapBottomRight = shellState.cornerCursorOverlap.bottomRight,
                    buttonLayout = settings.buttonLayout,
                    extraHints = dynamicLegendHints,
                    confirmActionLabel = dynamicConfirmLabel,
                    backActionLabel = dynamicBackLabel,
                    modifier = Modifier.fillMaxSize()
                )

                PrimaryEdgeProgressOverlay(
                    state = edgeProgressState,
                    insets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.fillMaxSize()
                )

                QuickSettingsBladeOverlay(
                    isOpen = shellState.isQuickSettingsBladeOpen,
                    inputMode = shellState.activeInputMode,
                    permissionState = settingsState.permissionState,
                    deviceQuickStatus = shellState.deviceQuickStatus,
                    batteryPercent = settingsState.hardwareTelemetry.batteryPercent,
                    isBatteryCharging = settingsState.hardwareTelemetry.isCharging,
                    telemetry = settingsState.hardwareTelemetry,
                    buttonLayout = settings.buttonLayout,
                    isDualScreenActive = isDualScreenActive,
                    swapScreensActive = settings.swapPrimaryAndSecondaryScreens,
                    isSecondaryManuallySleeping = shellState.isSecondaryManuallySleeping,
                    autoGamingDndActive = settings.autoGamingDnd,
                    gameCompanionActive = settings.persistentSecondaryOverlay,
                    mediaState = companionMedia,
                    recentNotifications = companionNotifications,
                    showMediaAndTicker = settings.showCompanionTicker,
                    hasUnreadNotifications = shellState.hasUnreadBladeNotifications,
                    notificationEdgePulseTick = shellState.notificationEdgePulseTick,
                    hapticsEnabled = settings.focusHapticsEnabled,
                    uiSoundsEnabled = settings.uiSoundsEnabled,
                    bladeNavEvents = shellViewModel.bladeNavEvents,
                    onOpen = shellViewModel::openQuickSettingsBlade,
                    onClose = shellViewModel::closeQuickSettingsBlade,
                    onBrightnessChanged = shellViewModel::setSystemBrightness,
                    onStepBrightness = shellViewModel::stepSystemBrightness,
                    isBrightnessSplitEnabled = settings.dualScreenBrightnessSplit,
                    topScreenBrightness = settings.topScreenBrightness,
                    bottomScreenBrightness = settings.bottomScreenBrightness,
                    onToggleBrightnessSplit = {
                        if (settings.dualScreenBrightnessSplit) {
                            val synced = maxOf(settings.topScreenBrightness, settings.bottomScreenBrightness)
                                .coerceIn(10, 255)
                            settingsViewModel.setDualScreenBrightnessSplit(
                                enabled = false,
                                syncSeedLevel = synced
                            )
                            if (settingsState.permissionState.canWriteSystemSettings) {
                                shellViewModel.setSystemBrightness(synced)
                            }
                        } else {
                            val seed = shellState.deviceQuickStatus.brightnessLevel.coerceIn(10, 255)
                            settingsViewModel.setDualScreenBrightnessSplit(
                                enabled = true,
                                syncSeedLevel = seed
                            )
                        }
                    },
                    onTopBrightnessChanged = { next ->
                        val clamped = next.coerceIn(10, 255)
                        settingsViewModel.setTopScreenBrightness(clamped)
                        if (settingsState.permissionState.canWriteSystemSettings) {
                            shellViewModel.setSystemBrightness(maxOf(clamped, settings.bottomScreenBrightness))
                        }
                    },
                    onBottomBrightnessChanged = { next ->
                        val clamped = next.coerceIn(10, 255)
                        settingsViewModel.setBottomScreenBrightness(clamped)
                        if (settingsState.permissionState.canWriteSystemSettings) {
                            shellViewModel.setSystemBrightness(maxOf(settings.topScreenBrightness, clamped))
                        }
                    },
                    onStepTopBrightness = { deltaPct ->
                        val currentPct = ((settings.topScreenBrightness / 255f) * 100f).toInt()
                        val nextPct = (currentPct + deltaPct).coerceIn(4, 100)
                        val clamped = ((nextPct / 100f) * 255f).toInt().coerceIn(10, 255)
                        settingsViewModel.setTopScreenBrightness(clamped)
                        if (settingsState.permissionState.canWriteSystemSettings) {
                            shellViewModel.setSystemBrightness(maxOf(clamped, settings.bottomScreenBrightness))
                        }
                    },
                    onStepBottomBrightness = { deltaPct ->
                        val currentPct = ((settings.bottomScreenBrightness / 255f) * 100f).toInt()
                        val nextPct = (currentPct + deltaPct).coerceIn(4, 100)
                        val clamped = ((nextPct / 100f) * 255f).toInt().coerceIn(10, 255)
                        settingsViewModel.setBottomScreenBrightness(clamped)
                        if (settingsState.permissionState.canWriteSystemSettings) {
                            shellViewModel.setSystemBrightness(maxOf(settings.topScreenBrightness, clamped))
                        }
                    },
                    onVolumePercentChanged = shellViewModel::setMediaVolumePercent,
                    onStepVolume = shellViewModel::stepMediaVolume,
                    onToggleMute = shellViewModel::toggleMediaMute,
                    onToggleSwapScreens = {
                        settingsViewModel.setSwapPrimaryAndSecondaryScreens(!settings.swapPrimaryAndSecondaryScreens)
                    },
                    onToggleSleepSecondScreen = onToggleSecondaryManualSleep,
                    onBluetoothAction = {
                        if (!settingsState.permissionState.hasBluetoothConnect &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        ) {
                            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            runCatching {
                                context.startActivity(
                                    shellViewModel.permissionsManager.createBluetoothSettingsIntent()
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    onWifiAction = {
                        runCatching {
                            context.startActivity(
                                shellViewModel.permissionsManager.createWifiSettingsIntent()
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onToggleAutoGamingDnd = {
                        val next = !settings.autoGamingDnd
                        if (next && !settingsState.permissionState.hasDndPolicyAccess) {
                            runCatching {
                                context.startActivity(
                                    shellViewModel.permissionsManager.createDndAccessIntent()
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        settingsViewModel.setAutoGamingDnd(next)
                    },
                    onToggleGameCompanion = {
                        val next = !settings.persistentSecondaryOverlay
                        if (next && !settingsState.permissionState.canDrawOverlays) {
                            runCatching {
                                context.startActivity(
                                    shellViewModel.permissionsManager.createOverlayPermissionIntent()
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        settingsViewModel.setPersistentSecondaryOverlay(next)
                    },
                    onRequestBrightnessPermission = {
                        runCatching {
                            context.startActivity(
                                shellViewModel.permissionsManager.createWriteSettingsIntent()
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onRequestNotificationAccess = {
                        runCatching {
                            context.startActivity(
                                shellViewModel.permissionsManager.createNotificationListenerIntent()
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    onRequestBluetoothPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            runCatching {
                                context.startActivity(
                                    shellViewModel.permissionsManager.createBluetoothSettingsIntent()
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    onMediaPrev = shellViewModel::skipMediaPrevious,
                    onMediaPlayPause = shellViewModel::toggleMediaPlayPause,
                    onMediaNext = shellViewModel::skipMediaNext,
                    onDismissNotification = shellViewModel::dismissCompanionNotification,
                    onClearAllNotifications = shellViewModel::clearAllCompanionNotifications,
                    modifier = Modifier.fillMaxSize()
                )

                // Host shared game dialogs (Quick Actions, Metadata Editor, Collections, Surprise Me,
                // and Missing Emulator picker) when active on Home, Downloads, or Companion triggers.
                if (shellState.currentTab != KoreTab.LOCAL_LIBRARY) {
                    var shellSingleGameEmulatorPicker by remember { mutableStateOf<GameEntity?>(null) }

                    val quickActionGame = remember(shellState.dialogs.quickActionGameId, libraryState.allGames) {
                        shellState.dialogs.quickActionGameId?.let { id ->
                            libraryState.allGames.firstOrNull { it.id == id }
                        }
                    }
                    if (quickActionGame != null) {
                        val memberIds = remember(quickActionGame.id, libraryState.collectionGameRefs) {
                            libraryState.collectionGameRefs
                                .filter { it.gameId == quickActionGame.id }
                                .mapTo(HashSet()) { it.collectionId }
                        }
                        QuickGameActionSheetDialog(
                            game = quickActionGame,
                            collections = libraryState.collections,
                            memberCollectionIds = memberIds,
                            onLaunch = { launchGameCoordinated(quickActionGame) },
                            onToggleFavorite = { libraryViewModel.toggleGameFavorite(quickActionGame) },
                            onOpenMetadataEditor = {
                                raViewModel.clearMd5VerificationState()
                                shellViewModel.openGameMetadataEditor(quickActionGame.id)
                            },
                            onOpenEmulatorPicker = { shellSingleGameEmulatorPicker = quickActionGame },
                            onToggleCollection = { collId, include ->
                                libraryViewModel.toggleGameInCollection(quickActionGame.id, collId, include)
                            },
                            onScrapeArt = { libraryViewModel.scrapeSingleGame(quickActionGame) },
                            onToggleHidden = {
                                libraryViewModel.setGameHidden(quickActionGame, !quickActionGame.isHidden)
                            },
                            onRemoveFromContinuePlaying = if (quickActionGame.lastPlayedAt != null) {
                                { libraryViewModel.removeFromContinuePlaying(quickActionGame) }
                            } else {
                                null
                            },
                            gridNavEvents = shellViewModel.gridNavEvents,
                            onDismiss = shellViewModel::closeQuickActionSheet
                        )
                    }

                    val editingGame = remember(shellState.dialogs.editingGameId, libraryState.allGames) {
                        shellState.dialogs.editingGameId?.let { id ->
                            libraryState.allGames.firstOrNull { it.id == id }
                        }
                    }
                    if (editingGame != null) {
                        val memberIds = remember(editingGame.id, libraryState.collectionGameRefs) {
                            libraryState.collectionGameRefs
                                .filter { it.gameId == editingGame.id }
                                .mapTo(HashSet()) { it.collectionId }
                        }
                        PerGameMetadataEditorDialog(
                            game = editingGame,
                            collections = libraryState.collections,
                            initialCollectionIds = memberIds,
                            md5State = md5VerificationState,
                            isRaConfigured = settings.showTrophiesPage && settings.isRaConfigured,
                            maxContentHeight = adaptiveLayout.maxDialogListHeight,
                            onVerifyMd5 = { raViewModel.verifyGameByMd5(editingGame, settings) },
                            onScrapeArt = { libraryViewModel.scrapeSingleGame(editingGame) },
                            onSave = { customTitle, customCoverUri, clearCover, fav, hidden, policy, collIds ->
                                libraryViewModel.saveGameMetadata(
                                    editingGame,
                                    customTitle,
                                    customCoverUri,
                                    clearCover,
                                    fav,
                                    hidden,
                                    policy,
                                    collIds
                                )
                            },
                            onDismiss = {
                                raViewModel.clearMd5VerificationState()
                                shellViewModel.closeGameMetadataEditor()
                            }
                        )
                    }

                    if (shellState.dialogs.showCollectionsManager) {
                        CollectionsManagerDialog(
                            collections = libraryState.collections,
                            onCreateCollection = libraryViewModel::createCollection,
                            onRenameCollection = libraryViewModel::renameCollection,
                            onDeleteCollection = libraryViewModel::deleteCollection,
                            onDismiss = shellViewModel::closeCollectionsManager
                        )
                    }

                    val surpriseGame = remember(shellState.dialogs.surpriseMeGameId, libraryState.allGames) {
                        shellState.dialogs.surpriseMeGameId?.let { id ->
                            libraryState.allGames.firstOrNull { it.id == id }
                        }
                    }
                    if (surpriseGame != null) {
                        SurpriseMeDialog(
                            game = surpriseGame,
                            onPlayNow = { launchGameCoordinated(surpriseGame) },
                            onRollAgain = { triggerSurpriseMeCoordinated(surpriseGame.id) },
                            onDismiss = shellViewModel::closeSurpriseMeDialog,
                            gridNavEvents = shellViewModel.gridNavEvents
                        )
                    }

                    val activeMissingPrompt = libraryState.missingEmulatorPrompt
                        ?: shellSingleGameEmulatorPicker?.let { game ->
                            MissingEmulatorPrompt(
                                game = game,
                                recommendedPresets = ConsoleCatalog.presetsForConsole(game.consoleSlug),
                                installedApps = libraryState.installedApps,
                                isMissingAlert = false
                            )
                        }

                    if (activeMissingPrompt != null) {
                        val promptGame = activeMissingPrompt.game
                        UnifiedEmulatorPickerDialog(
                            consoleSlug = promptGame.consoleSlug,
                            consoleOverride = libraryState.consoleOverrides[promptGame.consoleSlug],
                            inventory = libraryState.emulatorInventory,
                            targetGame = promptGame,
                            isMissingAlert = activeMissingPrompt.isMissingAlert,
                            packSnapshot = libraryState.obtainiumPack,
                            isDualScreenActive = isDualScreenActive,
                            hapticsEnabled = settings.focusHapticsEnabled,
                            uiSoundsEnabled = settings.uiSoundsEnabled,
                            maxContentHeight = adaptiveLayout.maxDialogListHeight,
                            gridNavEvents = shellViewModel.gridNavEvents,
                            letterJumpEvents = shellViewModel.letterJumpEvents,
                            onSetTextEditing = shellViewModel::setSettingsTextEditing,
                            onConfirmRetroArchCore = libraryViewModel::confirmRetroArchCoreInstalled,
                            onRevokeConfirmedCore = libraryViewModel::revokeConfirmedRetroArchCore,
                            onRescanNow = { libraryViewModel.rescanEmulators(silent = false, respectCooldown = false) },
                            onExternalInstallAction = libraryViewModel::markExternalEmulatorActionLaunched,
                            onLaunchResolvedNow = {
                                shellSingleGameEmulatorPicker = null
                                libraryViewModel.dismissMissingEmulatorPrompt()
                                launchGameCoordinated(promptGame)
                            },
                            onSelectAssignment = { assignment, launchImmediately ->
                                shellSingleGameEmulatorPicker = null
                                libraryViewModel.assignGameEmulator(
                                    game = promptGame,
                                    assignment = assignment,
                                    launchImmediately = launchImmediately,
                                    currentSettings = settings,
                                    onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                                    isDualScreenActive = isDualScreenActive
                                )
                            },
                            onDismiss = {
                                shellSingleGameEmulatorPicker = null
                                libraryViewModel.dismissMissingEmulatorPrompt()
                            }
                        )
                    }
                }

                if (settingsState.showUpdateDialog && availableRelease != null) {
                    GitHubUpdateDialog(
                        release = availableRelease,
                        apkDownloadState = settingsState.apkDownloadState,
                        maxContentHeight = adaptiveLayout.maxDialogListHeight,
                        isSafeUrl = settingsViewModel::isSafeGitHubUrl,
                        onStartDownload = settingsViewModel::downloadApkUpdate,
                        onCancelDownload = settingsViewModel::cancelApkUpdateDownload,
                        onSkipThisBuild = { settingsViewModel.dismissUpdateForTag(availableRelease.tagName) },
                        onDismiss = settingsViewModel::closeUpdateDialog
                    )
                }

                TopScreenModalOverlayHost(
                    state = topScreenModalHost,
                    modifier = Modifier.fillMaxSize()
                )

                val whatsNewContent = settingsState.activeWhatsNewSplash
                if (whatsNewContent != null && !settingsState.onboardingState.isActive) {
                    com.example.feature.updates.WhatsNewSplashOverlay(
                        content = whatsNewContent,
                        isControllerMode = shellState.activeInputMode == ShellInputMode.CONTROLLER,
                        onDismiss = settingsViewModel::dismissWhatsNewSplash,
                        navEvents = shellViewModel.whatsNewNavEvents,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (settingsState.onboardingState.isActive) {
                    val finishOnboardingAction: () -> Unit = {
                        settingsViewModel.completeOnboarding {
                            libraryViewModel.scanLibrary(silent = false)
                            libraryViewModel.rescanEmulators(silent = true, respectCooldown = false)
                        }
                    }
                    val onboardingEmuCount = libraryState.emulatorInventory.installedStandalone.size +
                        libraryState.emulatorInventory.installedRetroArch.size
                    com.example.feature.onboarding.OnboardingWizardOverlay(
                        onboardingState = settingsState.onboardingState,
                        settings = settings,
                        permissionState = settingsState.permissionState,
                        workspaceStatus = settingsState.workspaceStatus,
                        permissionsManager = shellViewModel.permissionsManager,
                        cloudState = cloudState,
                        raState = raState,
                        installedEmulatorCount = onboardingEmuCount,
                        detectedCoreCount = libraryState.emulatorInventory.detectedCores.size,
                        isScanningEmulators = libraryState.isScanningEmulators,
                        isDualScreenActive = isDualScreenActive,
                        useTransparentCards = homeHubState.config.useTransparentCards,
                        isControllerMode = shellState.activeInputMode == ShellInputMode.CONTROLLER,
                        navEvents = shellViewModel.onboardingNavEvents,
                        onSelectStep = settingsViewModel::setOnboardingStep,
                        onFocusedItemChanged = settingsViewModel::setOnboardingFocusedItem,
                        onShowSkipConfirm = settingsViewModel::setOnboardingShowSkipConfirm,
                        onSetAccountModal = settingsViewModel::setOnboardingAccountModal,
                        onToggleMorePermissions = settingsViewModel::toggleOnboardingMorePermissions,
                        onRefreshPermissions = refreshPermissionsAndStatus,
                        onSetButtonLayout = settingsViewModel::setButtonLayout,
                        onSetHaptics = settingsViewModel::setFocusHaptics,
                        onSetUiSounds = settingsViewModel::setUiSoundsEnabled,
                        onSetDisplayMode = settingsViewModel::setDisplayMode,
                        onSetRefreshRate = settingsViewModel::setAppRefreshRate,
                        onSetPerPageThemes = settingsViewModel::setPerPageThemesEnabled,
                        onSetOsAccent = settingsViewModel::setOsThemeAccent,
                        onSetBackdrop = settingsViewModel::setAtmosphericBackdropEnabled,
                        onApplyWorkspaceFolder = { rootPath ->
                            libraryViewModel.createFullWorkspace(
                                workspaceRootPath = rootPath,
                                useCustomRomsPath = false,
                                customRomsPath = "",
                                useCustomMediaPath = false,
                                customMediaPath = "",
                                onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                            )
                        },
                        onApplyMicroSdFolder = { sdPath ->
                            libraryViewModel.saveWorkspaceAndScan(
                                workspaceRootPath = settings.workspaceRootPath,
                                useCustomRomsPath = settings.useCustomRomsPath,
                                customRomsPath = settings.rootRomsPath,
                                useCustomMediaPath = settings.useCustomMediaPath,
                                customMediaPath = settings.customMediaPath,
                                useSecondaryRomsPath = true,
                                secondaryRomsPath = sdPath,
                                onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                            )
                        },
                        onCreateConsoleFolders = {
                            libraryViewModel.createFullWorkspace(
                                onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                            )
                        },
                        onRescanEmulators = { libraryViewModel.rescanEmulators(silent = false, respectCooldown = false) },
                        onApplyHomePreset = { preset -> homeHubViewModel?.applyPreset(preset) },
                        onSetTransparentCards = { enabled -> homeHubViewModel?.setTransparentCards(enabled) },
                        onSetShowAppsPage = settingsViewModel::setShowAppsPage,
                        onSetShowCloudPage = settingsViewModel::setShowCloudPage,
                        onSetShowTrophiesPage = settingsViewModel::setShowTrophiesPage,
                        onSetShowDownloadsPage = settingsViewModel::setShowDownloadsPage,
                        onRommLogin = { url, mode, user, pass, token ->
                            cloudViewModel.login(url, mode, user, pass, token)
                        },
                        onRaSaveAndSync = { user, key -> raViewModel.saveAndSync(user, key) },
                        onSetTextEditing = shellViewModel::setSettingsTextEditing,
                        onFinish = finishOnboardingAction,
                        onExitBackToSettings = settingsViewModel::exitOnboardingBackToSettings,
                        obtainiumPackVersionTag = libraryState.obtainiumPack.versionTag,
                        onOpenObtainiumPack = {
                            com.example.feature.emulator.launchExternalUrl(
                                context = context,
                                url = com.example.data.launcher.ObtainiumEmulationPackCatalog.OBTAINIUM_RELEASES_URL
                            ) {
                                libraryViewModel.markExternalEmulatorActionLaunched()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Single-Screen Live Interactive Preview Overlay (on dual-screen, Live Preview renders on Screen 2)
                val previewGame = gameCompanionState.previewGame
                if (!isDualScreenActive &&
                    gameCompanionViewModel != null &&
                    gameCompanionState.isLivePreviewOpen &&
                    previewGame != null
                ) {
                    val previewProfile = gameCompanionState.profileFor(previewGame.id)
                    val previewTweaks = gameCompanionState.effectiveTweaksFor(previewGame.id)
                    val safActions = rememberCompanionSafActions(
                        gameId = previewGame.id,
                        gameTitle = previewGame.displayTitle,
                        profile = previewProfile,
                        viewModel = gameCompanionViewModel
                    )
                    LaunchedEffect(
                        previewGame.id,
                        raState.highlightedLocalGameDetail,
                        raState.isLoadingLocalGameDetail
                    ) {
                        gameCompanionViewModel.updateActiveRaAchievements(
                            items = raState.highlightedLocalGameDetail?.achievements.orEmpty(),
                            isRefreshing = raState.isLoadingLocalGameDetail
                        )
                    }
                    BackHandler(enabled = true) {
                        gameCompanionViewModel.closeLivePreview()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.96f))
                            .testTag("single_screen_companion_preview_overlay")
                    ) {
                        GameCompanionDeck(
                            game = previewGame,
                            profile = previewProfile,
                            sessionElapsedMs = gameCompanionState.sessionElapsedMs,
                            speedrunState = gameCompanionState.speedrunState,
                            tweaks = previewTweaks,
                            shortcutsConfig = gameCompanionState.shortcutsConfig,
                            isExternalKeyboardConnected = gameCompanionState.shortcutCapture.isExternalKeyboardConnected,
                            pendingImportPreview = gameCompanionState.pendingImportPreview,
                            companionNotice = gameCompanionState.companionNotice,
                            recentQuickApps = gameCompanionState.recentQuickApps,
                            recentWalkthroughQueries = gameCompanionState.recentWalkthroughQueries,
                            focusHapticsEnabled = settings.focusHapticsEnabled,
                            isRaConfigured = settings.showTrophiesPage && settings.isRaConfigured,
                            raAchievements = gameCompanionState.activeRaAchievements,
                            isRaRefreshing = gameCompanionState.isRaRefreshing,
                            activeWalkthroughEngine = gameCompanionState.activeWalkthroughEngine,
                            installedApps = libraryState.installedApps,
                            effectiveRomsPath = settings.effectiveRomsPath,
                            isManualOledDimmed = gameCompanionState.isManualOledDimmed,
                            isPreviewMode = true,
                            onSetPerGameOverride = { enabled ->
                                gameCompanionViewModel.setGameTweaksOverrideEnabled(previewGame.id, enabled)
                            },
                            onUpdateEffectiveTweaks = { transform ->
                                gameCompanionViewModel.updateEffectiveTweaks(previewGame.id, transform)
                            },
                            onResetTweaksCategory = { category ->
                                gameCompanionViewModel.resetTweaksCategory(category, previewGame.id)
                            },
                            onToggleHotkeysEnabled = { enabled ->
                                gameCompanionViewModel.updateShortcutsConfig { it.copy(hotkeysEnabled = enabled) }
                            },
                            onDismissCompanionNotice = gameCompanionViewModel::dismissCompanionNotice,
                            onToggleWidget = { w -> gameCompanionViewModel.toggleWidget(previewGame.id, w) },
                            onMoveWidget = { from, to -> gameCompanionViewModel.moveWidget(previewGame.id, from, to) },
                            onResetHomeOnly = { gameCompanionViewModel.resetGameToHomeOnly(previewGame.id) },
                            onTogglePinAchievement = { id -> gameCompanionViewModel.togglePinnedAchievement(previewGame.id, id) },
                            onRefreshRaNow = {
                                gameCompanionViewModel.setRaRefreshing(true)
                                raViewModel.onLocalGameHighlighted(previewGame, settings)
                            },
                            onStartSpeedrun = { gameCompanionViewModel.startSpeedrun(previewGame.id) },
                            onPauseSpeedrun = gameCompanionViewModel::pauseSpeedrun,
                            onSplitSpeedrun = { gameCompanionViewModel.recordSpeedrunSplit(previewGame.id) },
                            onSkipSpeedrunSegment = { gameCompanionViewModel.skipSpeedrunSegment(previewGame.id) },
                            onUndoSpeedrunSplit = gameCompanionViewModel::undoLastSpeedrunSplit,
                            onRequestResetSpeedrun = { gameCompanionViewModel.requestResetSpeedrun(previewGame.id) },
                            onConfirmResetSpeedrun = { gameCompanionViewModel.confirmResetSpeedrun(previewGame.id) },
                            onDismissResetSpeedrun = gameCompanionViewModel::dismissResetSpeedrunDialog,
                            onConfirmSavePb = { gameCompanionViewModel.confirmSaveNewPb(previewGame.id) },
                            onDeclineSavePb = { gameCompanionViewModel.declineSaveNewPb(previewGame.id) },
                            onDismissAutoSavedPb = gameCompanionViewModel::dismissAutoSavedPbBanner,
                            onPromoteSimpleLaps = { gameCompanionViewModel.promoteSimpleLapsToSplits(previewGame.id) },
                            onUpdateSpeedrunMetadata = { gName, cat, offsetMs ->
                                gameCompanionViewModel.updateSpeedrunMetadata(previewGame.id, gName, cat, offsetMs)
                            },
                            onAddSpeedrunSplit = { name -> gameCompanionViewModel.addSpeedrunSplit(previewGame.id, name) },
                            onUpdateSpeedrunSplitDetails = { id, name, pbMs, bestMs ->
                                gameCompanionViewModel.updateSpeedrunSplitDetails(previewGame.id, id, name, pbMs, bestMs)
                            },
                            onDeleteSpeedrunSplit = { id -> gameCompanionViewModel.deleteSpeedrunSplit(previewGame.id, id) },
                            onMoveSpeedrunSplit = { from, to -> gameCompanionViewModel.moveSpeedrunSplit(previewGame.id, from, to) },
                            onRequestSpeedrunImportFile = safActions.launchSpeedrunImport,
                            onApplySpeedrunImportPreview = { gameCompanionViewModel.applySpeedrunImportPreview(previewGame.id) },
                            onDismissSpeedrunImportPreview = gameCompanionViewModel::dismissSpeedrunImportPreview,
                            onRequestSpeedrunExportFormat = safActions.launchSpeedrunExport,
                            onDispatchSpeedrunKeyEvent = { code, action, repeatCount ->
                                gameCompanionViewModel.dispatchLiveSpeedrunKeyEvent(previewGame.id, code, action, repeatCount)
                            },
                            onNotesChanged = { text -> gameCompanionViewModel.updateNotesText(previewGame.id, text) },
                            onAppendNoteSnippet = { snippet -> gameCompanionViewModel.appendNoteSnippet(previewGame.id, snippet) },
                            onAddNotePage = { title -> gameCompanionViewModel.addNotePage(previewGame.id, title) },
                            onDeleteNotePage = { pageId -> gameCompanionViewModel.deleteNotePage(previewGame.id, pageId) },
                            onUpdateNotePageBody = { pageId, body ->
                                gameCompanionViewModel.updateNotePageBody(previewGame.id, pageId, body)
                            },
                            onAppendNotePageSnippet = { pageId, snippet ->
                                gameCompanionViewModel.appendNotePageSnippet(previewGame.id, pageId, snippet)
                            },
                            onAddChecklistItem = { text -> gameCompanionViewModel.addChecklistItem(previewGame.id, text) },
                            onToggleChecklistItem = { id -> gameCompanionViewModel.toggleChecklistItem(previewGame.id, id) },
                            onDeleteChecklistItem = { id -> gameCompanionViewModel.deleteChecklistItem(previewGame.id, id) },
                            onResetAllChecklist = { gameCompanionViewModel.resetAllChecklistItems(previewGame.id) },
                            onExportNotes = safActions.launchNotesExport,
                            onAddPinnedApp = { pkg -> gameCompanionViewModel.addPinnedApp(previewGame.id, pkg) },
                            onRemovePinnedApp = { pkg -> gameCompanionViewModel.removePinnedApp(previewGame.id, pkg) },
                            onMovePinnedApp = { from, to -> gameCompanionViewModel.movePinnedApp(previewGame.id, from, to) },
                            onLaunchAppOnSecondScreen = { pkg ->
                                gameCompanionViewModel.recordQuickAppLaunch(pkg)
                                SecondaryDisplayLauncher.launchAppOnDisplay(context, pkg, getSecondaryDisplayId())
                            },
                            onSelectWalkthroughEngine = { engine -> gameCompanionViewModel.setWalkthroughEngine(engine) },
                            onLaunchUrlOnSecondScreen = { url ->
                                val targetDisplay = if (previewTweaks.guides.openOnSecondScreen) getSecondaryDisplayId() else null
                                SecondaryDisplayLauncher.launchUrlOnDisplay(context, url, targetDisplay)
                            },
                            onRecordWalkthroughSearch = gameCompanionViewModel::recordWalkthroughSearch,
                            onClearWalkthroughHistory = gameCompanionViewModel::clearWalkthroughHistory,
                            onAddGuideBookmark = { title, url ->
                                gameCompanionViewModel.addGuideBookmark(previewGame.id, title, url)
                            },
                            onDeleteGuideBookmark = { bookmarkId ->
                                gameCompanionViewModel.deleteGuideBookmark(previewGame.id, bookmarkId)
                            },
                            onSetManualOledDimmed = gameCompanionViewModel::setManualOledDimmed,
                            onReturnToKoreDs = { gameCompanionViewModel.closeLivePreview() },
                            onClosePreview = { gameCompanionViewModel.closeLivePreview() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                KoreGameLaunchSurgeOverlay(
                    game = launchingGameSurge,
                    accentColor = launchingGameSurge
                        ?.consoleSlug
                        ?.let { ConsoleCatalog.getBySlug(it)?.accentColorHex }
                        ?.let(::consoleAccentColor)
                        ?: osAccent,
                    reduceMotion = settings.reduceMotion,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
