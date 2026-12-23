package com.example

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.input.InputManager
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.EditText
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.core.di.AppContainer
import com.example.core.di.KoreViewModelFactory
import com.example.core.plugins.KoreTab
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.feature.cloud.CloudLibraryViewModel
import com.example.feature.companion.CompanionDeckHost
import com.example.feature.emulator.EmulatorManagerShortcut
import com.example.feature.gamecompanion.GameCompanionViewModel
import com.example.feature.gamecompanion.PhysicalKeyboardDetector
import com.example.feature.gamecompanion.SecondaryDisplayLauncher
import com.example.feature.home.HomeHubSheet
import com.example.feature.home.HomeHubViewModel
import com.example.feature.gamecompanion.SpeedrunAnalogDirection
import com.example.feature.gamecompanion.SpeedrunAnalogStick
import com.example.feature.gamecompanion.SpeedrunInputToken
import com.example.feature.gamecompanion.SpeedrunShortcutMatcher
import com.example.feature.library.LibraryShelf
import com.example.feature.library.LocalLibraryViewModel
import com.example.feature.onboarding.OnboardingAccountModal
import com.example.feature.retroachievements.RetroAchievementsViewModel
import com.example.feature.settings.SettingsViewModel
import com.example.feature.shell.ControllerInputRouter
import com.example.feature.shell.ControllerMotionEngine
import com.example.feature.shell.ControllerRouteDecision
import com.example.feature.shell.ControllerTapHoldTracker
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.NavDirection
import com.example.feature.shell.PageShortcutAction
import com.example.feature.shell.PrimaryDisplayHost
import com.example.feature.shell.SecondaryDisplayHost
import com.example.feature.shell.SettingsCategory
import com.example.feature.shell.SettingsFocusZone
import com.example.feature.shell.ShellViewModel
import com.example.feature.shell.TapHoldButton
import com.example.feature.thor.VirtualGamepadSink
import com.example.system.ControllerKeyCatalog
import com.example.system.ImmersiveModeController
import com.example.system.RefreshRateController
import com.example.ui.components.LocalTopScreenModalHost
import com.example.ui.components.TopScreenModalHostState
import com.example.ui.components.TopScreenModalOverlayHost
import com.example.ui.dualscreen.DualScreenBrightnessMath
import com.example.ui.dualscreen.DualScreenController
import com.example.ui.dualscreen.DualScreenSessionBridge
import com.example.ui.theme.KoreDSTheme
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.delay

/**
 * Slim Android Activity entry point for KoreDS.
 * Wires the application-scoped [AppContainer] into the 5 dedicated feature ViewModels,
 * manages dual-screen hardware presentation, OLED manual sleep & refresh rate, and delegates
 * hardware gamepad keys and analog axes through [ControllerInputRouter] and [ControllerMotionEngine].
 */
class MainActivity : ComponentActivity() {

    private val appContainer: AppContainer by lazy {
        AppContainer.getInstance(applicationContext)
    }

    private val viewModelFactory: KoreViewModelFactory by lazy {
        KoreViewModelFactory(appContainer)
    }

    private val shellViewModel: ShellViewModel by viewModels { viewModelFactory }
    private val libraryViewModel: LocalLibraryViewModel by viewModels { viewModelFactory }
    private val cloudViewModel: CloudLibraryViewModel by viewModels { viewModelFactory }
    private val raViewModel: RetroAchievementsViewModel by viewModels { viewModelFactory }
    private val settingsViewModel: SettingsViewModel by viewModels { viewModelFactory }
    private val gameCompanionViewModel: GameCompanionViewModel by viewModels { viewModelFactory }
    private val homeHubViewModel: HomeHubViewModel by viewModels { viewModelFactory }

    private var dualScreenController: DualScreenController? = null
    private var inputManager: InputManager? = null
    private var screenWakeReceiverRegistered: Boolean = false
    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refreshExternalKeyboardStatus()
        override fun onInputDeviceRemoved(deviceId: Int) = refreshExternalKeyboardStatus()
        override fun onInputDeviceChanged(deviceId: Int) = refreshExternalKeyboardStatus()
    }
    private val screenWakeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == Intent.ACTION_SCREEN_ON || action == Intent.ACTION_USER_PRESENT) {
                dualScreenController?.reclaimSecondaryDisplay(
                    forceReattach = true,
                    wakeFromSleep = false,
                    ensureSecondaryHomeTop = com.example.ui.dualscreen.DualScreenSessionBridge.isMainActivityResumed
                )
            }
        }
    }

    private fun refreshExternalKeyboardStatus() {
        gameCompanionViewModel.setExternalKeyboardConnected(
            PhysicalKeyboardDetector.isPhysicalKeyboardConnected(this)
        )
    }

    private val controllerMotionEngine: ControllerMotionEngine by lazy {
        ControllerMotionEngine(
            scope = lifecycleScope,
            onDirectionalStep = { dir ->
                val mode = settingsViewModel.settings.value.landscapeTopBarMode
                shellViewModel.onControllerDirectionalInput(mode)
                shellViewModel.onUserActivityForCornerPrompts()
                val gridEvent = when (dir) {
                    NavDirection.UP -> GridNavEvent.MOVE_UP
                    NavDirection.DOWN -> GridNavEvent.MOVE_DOWN
                    NavDirection.LEFT -> GridNavEvent.MOVE_LEFT
                    NavDirection.RIGHT -> GridNavEvent.MOVE_RIGHT
                }
                when {
                    settingsViewModel.onboardingState.value.isActive &&
                        !shellViewModel.isSettingsTextEditing.value -> shellViewModel.emitOnboardingNavEvent(gridEvent)
                    settingsViewModel.activeWhatsNewSplash.value != null -> shellViewModel.emitWhatsNewNavEvent(gridEvent)
                    shellViewModel.isQuickSettingsBladeOpen.value -> shellViewModel.emitBladeNavEvent(gridEvent)
                    isSettingsNavLocked() -> shellViewModel.emitSettingsNavEvent(gridEvent)
                    isPrimaryPageNavLocked() -> shellViewModel.emitGridNavEvent(gridEvent)
                    else -> synthesizeDpadKey(dir)
                }
            },
            onTriggerL2 = {
                shellViewModel.onControllerOtherButtonInput(settingsViewModel.settings.value.landscapeTopBarMode)
                shellViewModel.onUserActivityForCornerPrompts()
                handleTriggerL2()
            },
            onTriggerR2 = {
                shellViewModel.onControllerOtherButtonInput(settingsViewModel.settings.value.landscapeTopBarMode)
                shellViewModel.onUserActivityForCornerPrompts()
                handleTriggerR2()
            },
            onRightStickCompanionScroll = { deltaPx ->
                shellViewModel.onControllerOtherButtonInput(settingsViewModel.settings.value.landscapeTopBarMode)
                shellViewModel.onUserActivityForCornerPrompts()
                shellViewModel.emitCompanionScrollDelta(deltaPx)
            },
            onRightStickPage = { deltaPages ->
                shellViewModel.onControllerOtherButtonInput(settingsViewModel.settings.value.landscapeTopBarMode)
                shellViewModel.onUserActivityForCornerPrompts()
                val pageEvent = if (deltaPages < 0) GridNavEvent.PAGE_UP else GridNavEvent.PAGE_DOWN
                when {
                    settingsViewModel.onboardingState.value.isActive -> shellViewModel.emitOnboardingNavEvent(pageEvent)
                    shellViewModel.isQuickSettingsBladeOpen.value -> shellViewModel.emitBladeNavEvent(pageEvent)
                    isSettingsNavLocked() -> shellViewModel.emitSettingsNavEvent(pageEvent)
                    isPrimaryPageNavLocked() -> shellViewModel.emitGridNavEvent(pageEvent)
                }
            }
        )
    }

    private val tapHoldTracker: ControllerTapHoldTracker by lazy {
        ControllerTapHoldTracker(
            scope = lifecycleScope,
            holdThresholdMs = ControllerTapHoldTracker.DEFAULT_HOLD_THRESHOLD_MS,
            onTap = ::handleControllerTap,
            onHold = ::handleControllerHold
        )
    }

    private fun handleControllerTap(button: TapHoldButton) {
        if (settingsViewModel.onboardingState.value.isActive) return
        val s = settingsViewModel.settings.value
        val currentTab = shellViewModel.currentTab.value
        val emuManagerOpen = isEmulatorManagerOpen()
        val gameGridOpen = isGameGridActive()
        val bladeOpen = shellViewModel.isQuickSettingsBladeOpen.value

        when (button) {
            TapHoldButton.START -> {
                HapticHelper.performConfirmClick(this, s.focusHapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                controllerMotionEngine.reset()
                shellViewModel.toggleQuickSettingsBlade()
            }
            TapHoldButton.SEMANTIC_Y -> {
                if (bladeOpen || hasActiveModal()) return
                HapticHelper.performConfirmClick(this, s.focusHapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                shellViewModel.requestSearchFocus()
            }
            TapHoldButton.SEMANTIC_X -> {
                if (bladeOpen || hasActiveModal()) return
                HapticHelper.performConfirmClick(this, s.focusHapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                when {
                    emuManagerOpen -> {
                        shellViewModel.dispatchEmulatorManagerShortcut(
                            EmulatorManagerShortcut.RESET_FOCUSED_TO_AUTO
                        )
                    }
                    currentTab == KoreTab.LOCAL_LIBRARY && !gameGridOpen -> {
                        libraryViewModel.scanLibrary(silent = false)
                    }
                    currentTab == KoreTab.LOCAL_LIBRARY && gameGridOpen -> {
                        val entries = com.example.feature.library.GameSortOrder.entries
                        val cur = libraryViewModel.uiState.value.sortOrder
                        val next = entries[(entries.indexOf(cur) + 1) % entries.size]
                        libraryViewModel.setSortOrder(next)
                    }
                    currentTab in setOf(
                        KoreTab.HOME,
                        KoreTab.ANDROID_APPS,
                        KoreTab.CLOUD_LIBRARY,
                        KoreTab.RETRO_ACHIEVEMENTS,
                        KoreTab.DOWNLOADS
                    ) -> {
                        shellViewModel.emitPageShortcut(PageShortcutAction.TERTIARY_X)
                    }
                }
            }
        }
    }

    private fun handleControllerHold(button: TapHoldButton) {
        val s = settingsViewModel.settings.value
        val currentTab = shellViewModel.currentTab.value
        val emuManagerOpen = isEmulatorManagerOpen()
        val gameGridOpen = isGameGridActive()
        val bladeOpen = shellViewModel.isQuickSettingsBladeOpen.value

        if (bladeOpen || hasActiveModal()) return

        when (button) {
            TapHoldButton.SEMANTIC_Y -> {
                when {
                    emuManagerOpen -> {
                        HapticHelper.performFavoritePulse(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FAVORITE, s.uiSoundsEnabled)
                        shellViewModel.dispatchEmulatorManagerShortcut(
                            EmulatorManagerShortcut.SECONDARY_ACTION_Y
                        )
                    }
                    gameGridOpen -> {
                        libraryViewModel.highlightedGame.value?.let { game ->
                            HapticHelper.performFavoritePulse(this, s.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FAVORITE, s.uiSoundsEnabled)
                            libraryViewModel.toggleGameFavorite(game)
                        }
                    }
                    currentTab == KoreTab.HOME || currentTab == KoreTab.ANDROID_APPS -> {
                        HapticHelper.performFavoritePulse(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FAVORITE, s.uiSoundsEnabled)
                        shellViewModel.emitPageShortcut(PageShortcutAction.SECONDARY_Y)
                    }
                }
            }
            TapHoldButton.SEMANTIC_X -> {
                if (s.isDualScreenModeActive(shellViewModel.effectiveHardwareSecondaryConnected)) {
                    HapticHelper.performFavoritePulse(this, s.focusHapticsEnabled)
                    UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                    settingsViewModel.setSwapPrimaryAndSecondaryScreens(!s.swapPrimaryAndSecondaryScreens)
                }
            }
            TapHoldButton.START -> {
                when {
                    emuManagerOpen -> {
                        HapticHelper.performFavoritePulse(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                        shellViewModel.dispatchEmulatorManagerShortcut(
                            EmulatorManagerShortcut.JUMP_TO_ACTION_BAR
                        )
                    }
                    gameGridOpen -> {
                        libraryViewModel.highlightedGame.value?.let { game ->
                            HapticHelper.performFavoritePulse(this, s.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                            shellViewModel.openQuickActionSheet(game.id)
                        }
                    }
                    currentTab in setOf(KoreTab.HOME, KoreTab.ANDROID_APPS, KoreTab.DOWNLOADS) -> {
                        HapticHelper.performFavoritePulse(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                        shellViewModel.requestQuickActionBar()
                    }
                }
            }
        }
    }

    private fun prepareSecondaryForLaunch(
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean? = null
    ) {
        dualScreenController?.prepareForGameLaunch(
            consoleSlug = consoleSlug,
            allowPersistentOverlay = allowPersistentOverlay,
            forceReleaseSecondScreen = forceReleaseSecondScreen
        )
        shellViewModel.simulatePrepareSecondaryForLaunch(
            consoleSlug = consoleSlug,
            allowPersistentOverlay = allowPersistentOverlay,
            forceReleaseSecondScreen = forceReleaseSecondScreen,
            displayMode = settingsViewModel.settings.value.displayMode
        )
    }

    private fun toggleSecondaryManualSleep() {
        shellViewModel.toggleManualSleepWithPortraitSimFallback {
            dualScreenController?.toggleManualSleep()
        }
    }

    private fun jumpToHomePage(): Boolean {
        val s = settingsViewModel.settings.value
        currentFocus?.clearFocus()
        WindowCompat.getInsetsController(window, window.decorView)
            .hide(WindowInsetsCompat.Type.ime())
        shellViewModel.setSettingsTextEditing(false)
        shellViewModel.setCompanionSearchEditing(false)
        settingsViewModel.cancelFullBackupRestore()
        settingsViewModel.closeUpdateDialog()
        libraryViewModel.dismissMissingEmulatorPrompt()
        var guard = 0
        while (guard < 8 && shellViewModel.handleShellLevelBack()) {
            guard++
        }
        HapticHelper.performConfirmClick(this, s.focusHapticsEnabled)
        UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
        shellViewModel.selectTab(
            tab = KoreTab.HOME,
            onLeavingSettings = { settingsViewModel.setControllerTestCapturing(false) }
        )
        return true
    }

    private fun handleAynHomeReclaim() {
        val shellSnap = shellViewModel.uiState.value
        val wasSecondarySleepingOrReleased = shellSnap.isSecondaryManuallySleeping ||
            shellSnap.isSecondaryReleasedForLaunch ||
            libraryViewModel.missingEmulatorPrompt.value != null
        libraryViewModel.dismissMissingEmulatorPrompt()
        shellViewModel.reclaimSimulatedSecondaryDisplay()
        dualScreenController?.setManualSleep(false)
        dualScreenController?.reclaimSecondaryDisplay()
        onHostResumedRefresh()
        if (!wasSecondarySleepingOrReleased) {
            jumpToHomePage()
        }
    }

    private fun hasActiveModal(): Boolean {
        val dialogs = shellViewModel.dialogs.value
        return dialogs.hasAnyModalOpen ||
            shellViewModel.hasInlineModalOpen.value ||
            libraryViewModel.missingEmulatorPrompt.value != null ||
            settingsViewModel.showUpdateDialog.value ||
            settingsViewModel.activeWhatsNewSplash.value != null ||
            settingsViewModel.pendingFullBackupRestore.value != null
    }

    private fun isLocalLibraryGridLocked(): Boolean {
        if (currentFocus is EditText) return false
        if (hasActiveModal()) return false
        if (shellViewModel.currentTab.value != KoreTab.LOCAL_LIBRARY) return false
        if (shellViewModel.isCompanionSearchEditing.value) return false
        val isRootSearching = libraryViewModel.selectedConsoleSlug.value == null &&
            libraryViewModel.activeShelf.value == LibraryShelf.AllConsoles &&
            libraryViewModel.searchQuery.value.isNotBlank()
        return !isRootSearching
    }

    private fun isEmulatorManagerNavLocked(): Boolean {
        if (currentFocus is EditText) return false
        if (shellViewModel.isSettingsTextEditing.value) return false
        if (shellViewModel.isCompanionSearchEditing.value) return false
        return shellViewModel.currentTab.value == KoreTab.SETTINGS &&
            shellViewModel.showEmulatorManager.value &&
            !shellViewModel.dialogs.value.hasAnyModalOpen &&
            libraryViewModel.missingEmulatorPrompt.value == null &&
            !settingsViewModel.showUpdateDialog.value &&
            settingsViewModel.pendingFullBackupRestore.value == null
    }

    private fun isInlinePickerModalNavLocked(): Boolean {
        if (currentFocus is EditText) return false
        if (shellViewModel.isSettingsTextEditing.value) return false
        if (shellViewModel.isCompanionSearchEditing.value) return false
        val dialogs = shellViewModel.dialogs.value
        return libraryViewModel.missingEmulatorPrompt.value != null ||
            dialogs.consoleEmulatorDialogSlug != null ||
            dialogs.quickActionGameId != null ||
            dialogs.surpriseMeGameId != null ||
            shellViewModel.hasInlineModalOpen.value
    }

    private fun isPrimaryPageNavLocked(): Boolean {
        if (settingsViewModel.onboardingState.value.isActive) return false
        if (currentFocus is EditText) return false
        if (shellViewModel.isSettingsTextEditing.value) return false
        if (shellViewModel.isCompanionSearchEditing.value) return false
        if (isEmulatorManagerNavLocked() || isInlinePickerModalNavLocked()) return true
        if (hasActiveModal()) return false
        return when (shellViewModel.currentTab.value) {
            KoreTab.HOME -> true
            KoreTab.LOCAL_LIBRARY -> isLocalLibraryGridLocked()
            KoreTab.ANDROID_APPS -> true
            KoreTab.CLOUD_LIBRARY -> true
            KoreTab.RETRO_ACHIEVEMENTS -> true
            KoreTab.DOWNLOADS -> true
            KoreTab.SETTINGS -> false
        }
    }

    private fun isGameGridActive(): Boolean {
        if (hasActiveModal()) return false
        if (shellViewModel.currentTab.value != KoreTab.LOCAL_LIBRARY) return false
        return libraryViewModel.selectedConsoleSlug.value != null ||
            libraryViewModel.activeShelf.value != LibraryShelf.AllConsoles
    }

    private fun isAndroidAppsGridActive(): Boolean {
        if (hasActiveModal()) return false
        if (shellViewModel.isSettingsTextEditing.value || currentFocus is EditText) return false
        return shellViewModel.currentTab.value == KoreTab.ANDROID_APPS
    }

    private fun isEmulatorPickerTriggerActive(): Boolean {
        val dialogs = shellViewModel.dialogs.value
        return (isEmulatorManagerNavLocked() && shellViewModel.hasInlineModalOpen.value) ||
            libraryViewModel.missingEmulatorPrompt.value != null ||
            dialogs.consoleEmulatorDialogSlug != null ||
            (shellViewModel.currentTab.value == KoreTab.LOCAL_LIBRARY && shellViewModel.hasInlineModalOpen.value)
    }

    private fun isEmulatorManagerOpen(): Boolean {
        return shellViewModel.currentTab.value == KoreTab.SETTINGS &&
            shellViewModel.showEmulatorManager.value &&
            !hasActiveModal()
    }

    private fun isSettingsTabOpen(): Boolean {
        return shellViewModel.currentTab.value == KoreTab.SETTINGS &&
            !shellViewModel.showEmulatorManager.value &&
            !hasActiveModal()
    }

    private fun isSettingsNavLocked(): Boolean {
        if (settingsViewModel.onboardingState.value.isActive) return false
        if (currentFocus is EditText || shellViewModel.isSettingsTextEditing.value) return false
        if (shellViewModel.currentTab.value != KoreTab.SETTINGS || shellViewModel.showEmulatorManager.value) {
            return false
        }
        if (shellViewModel.dialogs.value.hasAnyModalOpen ||
            libraryViewModel.missingEmulatorPrompt.value != null ||
            settingsViewModel.showUpdateDialog.value ||
            settingsViewModel.activeWhatsNewSplash.value != null
        ) {
            return false
        }
        return true
    }

    private fun handleTopLevelPageSwitch(delta: Int) {
        val s = settingsViewModel.settings.value
        if (settingsViewModel.onboardingState.value.isActive ||
            shellViewModel.isQuickSettingsBladeOpen.value ||
            settingsViewModel.activeWhatsNewSplash.value != null ||
            settingsViewModel.controllerTesterState.value.isCapturing ||
            currentFocus is EditText ||
            shellViewModel.isSettingsTextEditing.value ||
            shellViewModel.isCompanionSearchEditing.value
        ) {
            return
        }
        if (hasActiveModal()) {
            HapticHelper.performBoundaryThud(this, s.focusHapticsEnabled)
            UiSoundEngine.play(UiSoundEffect.BOUNDARY, s.uiSoundsEnabled)
            return
        }
        controllerMotionEngine.resetDirectionalHolds()
        val hitBoundary = shellViewModel.cycleTabWithBoundary(
            delta = delta,
            landscapeTopBarMode = s.landscapeTopBarMode,
            onLeavingSettings = { settingsViewModel.setControllerTestCapturing(false) },
            onEnteringSettings = { settingsViewModel.refreshHardwareTelemetry() }
        )
        if (hitBoundary) {
            HapticHelper.performBoundaryThud(this, s.focusHapticsEnabled)
            UiSoundEngine.play(UiSoundEffect.BOUNDARY, s.uiSoundsEnabled)
        } else {
            HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
        }
    }

    private fun handleTriggerL2() = handleTopLevelPageSwitch(-1)

    private fun handleTriggerR2() = handleTopLevelPageSwitch(1)

    @SuppressLint("RestrictedApi")
    private fun synthesizeDpadKey(direction: NavDirection) {
        val keyCode = when (direction) {
            NavDirection.UP -> KeyEvent.KEYCODE_DPAD_UP
            NavDirection.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
            NavDirection.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
            NavDirection.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
        }
        val now = android.os.SystemClock.uptimeMillis()
        val downEvent = KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0)
        val upEvent = KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0)
        if (dualScreenController?.dispatchSyntheticKeyToPresentationIfFocused(downEvent) == true) {
            dualScreenController?.dispatchSyntheticKeyToPresentationIfFocused(upEvent)
        } else {
            super.dispatchKeyEvent(downEvent)
            super.dispatchKeyEvent(upEvent)
        }
    }

    private fun onHostResumedRefresh() {
        settingsViewModel.refreshPermissions()
        settingsViewModel.restoreGamingDndOnResume()
        shellViewModel.refreshQuickStatus()
        libraryViewModel.recordForegroundPlaytimeOnResume()
        libraryViewModel.pruneUninstalledPinnedAndroidApps()
        libraryViewModel.rescanEmulators(
            silent = true,
            respectCooldown = !libraryViewModel.shouldImmediateRescanOnResume()
        )
        libraryViewModel.checkForPendingLibraryChanges()
        settingsViewModel.refreshHardwareTelemetry()
        homeHubViewModel.onHostResumed(this)
    }

    private fun handleUnifiedBackAction(): Boolean {
        val s = settingsViewModel.settings.value
        if (gameCompanionViewModel.isCapturingShortcut) {
            gameCompanionViewModel.cancelShortcutCapture()
            UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            return true
        }
        if (gameCompanionViewModel.uiState.value.isLivePreviewOpen) {
            gameCompanionViewModel.closeLivePreview()
            UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            return true
        }
        if (settingsViewModel.controllerTesterState.value.isCapturing) {
            settingsViewModel.setControllerTestCapturing(false)
            return true
        }
        if (settingsViewModel.pendingFullBackupRestore.value != null) {
            settingsViewModel.cancelFullBackupRestore()
            UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            return true
        }
        val obState = settingsViewModel.onboardingState.value
        if (obState.isActive) {
            when {
                obState.activeAccountModal != OnboardingAccountModal.NONE -> {
                    settingsViewModel.setOnboardingAccountModal(OnboardingAccountModal.NONE)
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                }
                obState.showSkipConfirmDialog -> {
                    settingsViewModel.setOnboardingShowSkipConfirm(false)
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                }
                obState.currentStep.index > 0 -> {
                    settingsViewModel.stepOnboarding(-1)
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                }
                obState.isRerunFromSettings -> {
                    settingsViewModel.exitOnboardingBackToSettings()
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                }
            }
            return true
        }
        if (settingsViewModel.activeWhatsNewSplash.value != null) {
            settingsViewModel.dismissWhatsNewSplash()
            UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            return true
        }
        if (settingsViewModel.showUpdateDialog.value) {
            settingsViewModel.closeUpdateDialog()
            UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            return true
        }
        if (libraryViewModel.missingEmulatorPrompt.value != null) {
            libraryViewModel.dismissMissingEmulatorPrompt()
            UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            return true
        }
        if (shellViewModel.handleShellLevelBack()) {
            UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            return true
        }
        // Strict No-Tab-Jump Rule: Back never switches top-level pages anywhere
        return when (shellViewModel.currentTab.value) {
            KoreTab.HOME -> {
                val hubState = homeHubViewModel.uiState.value
                when {
                    hubState.activeSheet != HomeHubSheet.None -> {
                        UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                        homeHubViewModel.closeSheet()
                    }
                    hubState.isEditMode -> {
                        UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                        homeHubViewModel.setEditMode(false)
                    }
                    libraryViewModel.searchQuery.value.isNotBlank() -> {
                        UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                        libraryViewModel.setSearchQuery("")
                    }
                }
                true
            }
            KoreTab.LOCAL_LIBRARY -> {
                if (libraryViewModel.selectedConsoleSlug.value != null ||
                    libraryViewModel.activeShelf.value != LibraryShelf.AllConsoles
                ) {
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                    libraryViewModel.closeConsoleFolder(raViewModel::clearLocalGamePreview)
                } else if (libraryViewModel.searchQuery.value.isNotBlank()) {
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                    libraryViewModel.setSearchQuery("")
                }
                true
            }
            KoreTab.ANDROID_APPS -> true
            KoreTab.CLOUD_LIBRARY -> {
                if (cloudViewModel.selectedPlatform.value != null) {
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                    cloudViewModel.closePlatform()
                }
                true
            }
            KoreTab.RETRO_ACHIEVEMENTS -> true
            KoreTab.DOWNLOADS -> true
            KoreTab.SETTINGS -> {
                if (shellViewModel.settingsFocusZone.value == SettingsFocusZone.CATEGORY_CONTENT) {
                    UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
                    shellViewModel.setSettingsFocusZone(SettingsFocusZone.CATEGORY_RAIL)
                }
                true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialSettings = settingsViewModel.settings.value
        RefreshRateController.applyToWindow(window, initialSettings.appRefreshRate)
        ImmersiveModeController.applyToWindow(window, initialSettings.immersiveMode)

        inputManager = getSystemService(Context.INPUT_SERVICE) as? InputManager
        inputManager?.registerInputDeviceListener(inputDeviceListener, null)
        refreshExternalKeyboardStatus()

        dualScreenController = DualScreenController(
            context = this,
            lifecycleOwner = this,
            viewModelStoreOwner = this,
            savedStateRegistryOwner = this,
            onSecondaryConnectionChanged = { connected ->
                shellViewModel.setHardwareSecondaryConnected(connected)
            },
            onOverlayActiveChanged = { overlayActive ->
                shellViewModel.setSecondaryOverlayActive(overlayActive)
            },
            onManualSleepChanged = { sleeping ->
                shellViewModel.setSecondaryManuallySleeping(sleeping)
            },
            onForwardKeyEvent = { event, presentationSuperDispatch ->
                handleKeyEventInternal(
                    keyCode = event.keyCode,
                    action = event.action,
                    repeatCount = event.repeatCount,
                    buttonLayoutOverride = null,
                    originalEvent = event,
                    syntheticKeyDispatcher = presentationSuperDispatch
                )
            },
            onForwardMotionEvent = { motionEvent ->
                dispatchGenericMotionEvent(motionEvent)
            },
            onSecondaryNonTextTouchUp = {
                window?.decorView?.post {
                    if (!shellViewModel.isCompanionSearchEditing.value) {
                        window?.decorView?.requestFocus()
                    }
                }
            },
            secondaryContent = {
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides this@MainActivity,
                    LocalOnBackPressedDispatcherOwner provides this@MainActivity
                ) {
                    val secondarySettings by settingsViewModel.settings.collectAsStateWithLifecycle()
                    val secondaryTab by shellViewModel.currentTab.collectAsStateWithLifecycle()
                    KoreDSTheme(
                        osAccent = secondarySettings.osThemeAccent,
                        atmosphericBackdrop = secondarySettings.atmosphericBackdropEnabled,
                        reduceMotion = secondarySettings.reduceMotion,
                        activeTab = secondaryTab,
                        perPageThemesEnabled = secondarySettings.perPageThemesEnabled,
                        backdropStyle = secondarySettings.consoleBackdropStyle,
                        soundPack = secondarySettings.effectiveSoundPack
                    ) {
                        SecondaryDisplayHost(
                            shellViewModel = shellViewModel,
                            libraryViewModel = libraryViewModel,
                            cloudViewModel = cloudViewModel,
                            raViewModel = raViewModel,
                            settingsViewModel = settingsViewModel,
                            gameCompanionViewModel = gameCompanionViewModel,
                            homeHubViewModel = homeHubViewModel,
                            onPrepareSecondaryDisplay = ::prepareSecondaryForLaunch,
                            onToggleSecondaryManualSleep = ::toggleSecondaryManualSleep,
                            getSecondaryDisplayId = { dualScreenController?.getSecondaryDisplayId() },
                            onReturnToKoreDs = { SecondaryDisplayLauncher.returnToKoreDs(this@MainActivity) }
                        )
                    }
                }
            },
            overlayContent = {
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides this@MainActivity,
                    LocalOnBackPressedDispatcherOwner provides this@MainActivity
                ) {
                    val overlaySettings by settingsViewModel.settings.collectAsStateWithLifecycle()
                    val overlayTab by shellViewModel.currentTab.collectAsStateWithLifecycle()
                    KoreDSTheme(
                        osAccent = overlaySettings.osThemeAccent,
                        atmosphericBackdrop = overlaySettings.atmosphericBackdropEnabled,
                        reduceMotion = overlaySettings.reduceMotion,
                        activeTab = overlayTab,
                        perPageThemesEnabled = overlaySettings.perPageThemesEnabled,
                        backdropStyle = overlaySettings.consoleBackdropStyle,
                        soundPack = overlaySettings.effectiveSoundPack
                    ) {
                        val overlayModalHost = remember { TopScreenModalHostState() }
                        Box(modifier = Modifier.fillMaxSize()) {
                            CompositionLocalProvider(LocalTopScreenModalHost provides overlayModalHost) {
                                CompanionDeckHost(
                                    shellViewModel = shellViewModel,
                                    libraryViewModel = libraryViewModel,
                                    cloudViewModel = cloudViewModel,
                                    raViewModel = raViewModel,
                                    settingsViewModel = settingsViewModel,
                                    gameCompanionViewModel = gameCompanionViewModel,
                                    homeHubViewModel = homeHubViewModel,
                                    onPrepareSecondaryDisplay = ::prepareSecondaryForLaunch,
                                    onToggleSecondaryManualSleep = ::toggleSecondaryManualSleep,
                                    onSetOverlayImeFocusable = { focusable ->
                                        dualScreenController?.setOverlayImeFocusable(focusable)
                                    },
                                    onSetOverlayMinimizedToPill = { minimized, alignLeft ->
                                        dualScreenController?.setOverlayMinimizedToEdgePill(minimized, alignLeft)
                                    },
                                    getSecondaryDisplayId = { dualScreenController?.getSecondaryDisplayId() },
                                    onReturnToKoreDs = { SecondaryDisplayLauncher.returnToKoreDs(this@MainActivity) },
                                    allowRuntimePermissionLaunchers = false,
                                    forceLocalGameOverlay = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            TopScreenModalOverlayHost(
                                state = overlayModalHost,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        )

        if (!screenWakeReceiverRegistered) {
            val wakeFilter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    this,
                    screenWakeReceiver,
                    wakeFilter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                screenWakeReceiverRegistered = true
            }
        }
        DualScreenSessionBridge.onSecondaryHomeWoke = {
            runOnUiThread {
                if (DualScreenSessionBridge.isMainActivityResumed) {
                    dualScreenController?.reclaimSecondaryDisplay(
                        forceReattach = true,
                        wakeFromSleep = true,
                        ensureSecondaryHomeTop = false
                    )
                }
            }
        }

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
            val hardwareSecondary by shellViewModel.hardwareSecondaryConnected.collectAsStateWithLifecycle()
            val isCompanionSearchEditing by shellViewModel.isCompanionSearchEditing.collectAsStateWithLifecycle()
            val currentTab by shellViewModel.currentTab.collectAsStateWithLifecycle()
            val isQuickBladeOpen by shellViewModel.isQuickSettingsBladeOpen.collectAsStateWithLifecycle()
            val deviceQuickStatus by shellViewModel.deviceQuickStatus.collectAsStateWithLifecycle()

            val isDualScreenActive = settings.isDualScreenModeActive(hardwareSecondary)
            val useHardwareDualScreen = isDualScreenActive && hardwareSecondary
            val swapHardwareScreens = useHardwareDualScreen && settings.swapPrimaryAndSecondaryScreens

            val brightnessPlan = remember(
                isDualScreenActive,
                settings.dualScreenBrightnessSplit,
                deviceQuickStatus.brightnessLevel,
                settings.topScreenBrightness,
                settings.bottomScreenBrightness,
                swapHardwareScreens
            ) {
                DualScreenBrightnessMath.compute(
                    isDualScreenActive = isDualScreenActive,
                    isSplitEnabled = settings.dualScreenBrightnessSplit,
                    syncedBrightnessLevel = deviceQuickStatus.brightnessLevel,
                    topScreenBrightness = settings.topScreenBrightness,
                    bottomScreenBrightness = settings.bottomScreenBrightness,
                    swapScreens = swapHardwareScreens
                )
            }

            LaunchedEffect(brightnessPlan) {
                window?.let { win ->
                    val lp = win.attributes
                    if (lp.screenBrightness != brightnessPlan.primaryWindowBrightness) {
                        lp.screenBrightness = brightnessPlan.primaryWindowBrightness
                        win.attributes = lp
                    }
                }
                dualScreenController?.setSecondaryBrightness(
                    windowBrightness = brightnessPlan.secondaryWindowBrightness,
                    oledDimAlpha = brightnessPlan.secondaryOledDimAlpha
                )
            }

            LaunchedEffect(settings.appRefreshRate) {
                RefreshRateController.applyToWindow(window, settings.appRefreshRate)
                dualScreenController?.setTargetRefreshRate(settings.appRefreshRate)
            }

            LaunchedEffect(settings.immersiveMode) {
                ImmersiveModeController.applyToWindow(window, settings.immersiveMode)
                dualScreenController?.setImmersiveMode(settings.immersiveMode)
            }

            LaunchedEffect(settings.displayMode, swapHardwareScreens, isCompanionSearchEditing) {
                dualScreenController?.setDualScreenPresentationAllowed(
                    settings.displayMode != DisplayMode.SINGLE_SCREEN
                )
                dualScreenController?.setSecondaryFocusable(swapHardwareScreens || isCompanionSearchEditing)
            }

            LaunchedEffect(
                currentTab,
                isQuickBladeOpen,
                settings.workspaceRootPath,
                settings.effectiveRomsPath,
                settings.effectiveMediaPath,
                settings.appRefreshRate
            ) {
                settingsViewModel.refreshHardwareTelemetry()
                settingsViewModel.refreshWorkspaceStatus(settings)
                if (currentTab == KoreTab.HOME || currentTab == KoreTab.SETTINGS ||
                    currentTab == KoreTab.DOWNLOADS || isQuickBladeOpen
                ) {
                    if (currentTab == KoreTab.SETTINGS || currentTab == KoreTab.DOWNLOADS) {
                        settingsViewModel.refreshStorageMaintenance(settings)
                    }
                    while (true) {
                        delay(if (currentTab == KoreTab.HOME && !isQuickBladeOpen) 4000L else 2500L)
                        settingsViewModel.refreshHardwareTelemetry()
                    }
                }
            }

            LaunchedEffect(settings.uiSoundsEnabled, settings.consoleSoundPack) {
                com.example.util.UiSoundEngine.setActiveSoundPack(settings.effectiveSoundPack)
            }

            KoreDSTheme(
                osAccent = settings.osThemeAccent,
                atmosphericBackdrop = settings.atmosphericBackdropEnabled,
                reduceMotion = settings.reduceMotion,
                activeTab = currentTab,
                perPageThemesEnabled = settings.perPageThemesEnabled,
                backdropStyle = settings.consoleBackdropStyle,
                soundPack = settings.effectiveSoundPack
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PrimaryDisplayHost(
                        shellViewModel = shellViewModel,
                        libraryViewModel = libraryViewModel,
                        cloudViewModel = cloudViewModel,
                        raViewModel = raViewModel,
                        settingsViewModel = settingsViewModel,
                        gameCompanionViewModel = gameCompanionViewModel,
                        homeHubViewModel = homeHubViewModel,
                        onPrepareSecondaryDisplay = ::prepareSecondaryForLaunch,
                        onToggleSecondaryManualSleep = ::toggleSecondaryManualSleep,
                        getSecondaryDisplayId = { dualScreenController?.getSecondaryDisplayId() },
                        onReturnToKoreDs = { SecondaryDisplayLauncher.returnToKoreDs(this@MainActivity) },
                        virtualGamepadSink = virtualGamepadSink
                    )
                    if (brightnessPlan.primaryOledDimAlpha > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .focusProperties { canFocus = false }
                                .background(Color.Black.copy(alpha = brightnessPlan.primaryOledDimAlpha))
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val returningFromExternalGame = libraryViewModel.hasActiveExternalGameSession()
        val fromSecondaryHome = intent.getBooleanExtra(SecondaryHomeActivity.EXTRA_FROM_SECONDARY_HOME, false)
        val isHomePress = intent.hasCategory(Intent.CATEGORY_HOME)
        gameCompanionViewModel.endLiveSession()
        onHostResumedRefresh()
        val current = settingsViewModel.settings.value
        RefreshRateController.applyToWindow(window, current.appRefreshRate)
        ImmersiveModeController.applyToWindow(window, current.immersiveMode)
        dualScreenController?.reclaimSecondaryDisplay(
            forceReattach = true,
            wakeFromSleep = isHomePress || fromSecondaryHome,
            ensureSecondaryHomeTop = !fromSecondaryHome
        )
        // Pressing physical Home while already inside KoreDS jumps to Home;
        // returning from a launched external emulator preserves the exact console folder & game card!
        if (!returningFromExternalGame && isHomePress && !fromSecondaryHome) {
            jumpToHomePage()
        }
    }

    override fun onResume() {
        super.onResume()
        gameCompanionViewModel.endLiveSession()
        onHostResumedRefresh()
        val current = settingsViewModel.settings.value
        RefreshRateController.applyToWindow(window, current.appRefreshRate)
        ImmersiveModeController.applyToWindow(window, current.immersiveMode)
        dualScreenController?.setTargetRefreshRate(current.appRefreshRate)
        dualScreenController?.setImmersiveMode(current.immersiveMode)
        dualScreenController?.setDualScreenPresentationAllowed(
            current.displayMode != DisplayMode.SINGLE_SCREEN
        )
        dualScreenController?.start(ensureSecondaryHomeTop = true)
    }

    override fun onPause() {
        dualScreenController?.onHostPaused()
        controllerMotionEngine.reset()
        tapHoldTracker.cancelAll()
        settingsViewModel.setControllerTestCapturing(false)
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            ImmersiveModeController.applyToWindow(window, settingsViewModel.settings.value.immersiveMode)
            dualScreenController?.reclaimSecondaryDisplay(
                forceReattach = false,
                wakeFromSleep = false,
                ensureSecondaryHomeTop = false
            )
        } else {
            controllerMotionEngine.reset()
            tapHoldTracker.cancelAll()
        }
    }

    override fun onStop() {
        controllerMotionEngine.reset()
        tapHoldTracker.cancelAll()
        dualScreenController?.onHostStopped()
        super.onStop()
    }

    override fun onDestroy() {
        inputManager?.unregisterInputDeviceListener(inputDeviceListener)
        if (screenWakeReceiverRegistered) {
            runCatching { unregisterReceiver(screenWakeReceiver) }
            screenWakeReceiverRegistered = false
        }
        DualScreenSessionBridge.onSecondaryHomeWoke = null
        controllerMotionEngine.reset()
        tapHoldTracker.cancelAll()
        dualScreenController?.stop()
        super.onDestroy()
    }

    private var virtualLeftX: Float = 0f
    private var virtualLeftY: Float = 0f
    private var virtualRightX: Float = 0f
    private var virtualRightY: Float = 0f
    private var virtualLTrigger: Float = 0f
    private var virtualRTrigger: Float = 0f

    private val virtualGamepadSink by lazy {
        VirtualGamepadSink(
            onButtonEvent = { keyCode, isDown ->
                val action = if (isDown) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP
                handleKeyEventInternal(
                    keyCode = keyCode,
                    action = action,
                    repeatCount = 0,
                    buttonLayoutOverride = null,
                    originalEvent = null
                )
            },
            onLeftStickChanged = { x, y ->
                virtualLeftX = x
                virtualLeftY = y
                dispatchVirtualAxes()
            },
            onRightStickChanged = { x, y ->
                virtualRightX = x
                virtualRightY = y
                dispatchVirtualAxes()
            },
            onTriggerChanged = { isLeft, pressed ->
                if (isLeft) {
                    virtualLTrigger = if (pressed) 1f else 0f
                } else {
                    virtualRTrigger = if (pressed) 1f else 0f
                }
                val triggerKey = if (isLeft) KeyEvent.KEYCODE_BUTTON_L2 else KeyEvent.KEYCODE_BUTTON_R2
                if (settingsViewModel.controllerTesterState.value.isCapturing) {
                    settingsViewModel.onControllerTestKeyEvent(triggerKey, pressed)
                } else {
                    dispatchVirtualAxes()
                }
            },
            onAynHomeReclaimPressed = ::handleAynHomeReclaim
        )
    }

    private fun isCompanionActivelyScrollable(): Boolean {
        val s = settingsViewModel.settings.value
        val shellSnap = shellViewModel.uiState.value
        return s.isDualScreenModeActive(shellSnap.hardwareSecondaryConnected) &&
            !shellSnap.isSecondaryManuallySleeping &&
            !shellSnap.isSecondaryReleasedForLaunch
    }

    private fun extractVirtualAnalogTokens(
        leftX: Float,
        leftY: Float,
        rightX: Float,
        rightY: Float,
        threshold: Float = 0.65f
    ): List<SpeedrunInputToken> {
        val out = mutableListOf<SpeedrunInputToken>()
        fun addAxis(stick: SpeedrunAnalogStick, x: Float, y: Float) {
            val ax = kotlin.math.abs(x)
            val ay = kotlin.math.abs(y)
            if (ax < threshold && ay < threshold) return
            if (ax >= ay) {
                out += SpeedrunInputToken.analog(
                    stick,
                    if (x > 0f) SpeedrunAnalogDirection.RIGHT else SpeedrunAnalogDirection.LEFT
                )
            } else {
                out += SpeedrunInputToken.analog(
                    stick,
                    if (y > 0f) SpeedrunAnalogDirection.DOWN else SpeedrunAnalogDirection.UP
                )
            }
        }
        addAxis(SpeedrunAnalogStick.LEFT, leftX, leftY)
        addAxis(SpeedrunAnalogStick.RIGHT, rightX, rightY)
        return out
    }

    private fun dispatchVirtualAxes() {
        if (currentFocus is EditText) return
        if (gameCompanionViewModel.isCapturingShortcut) {
            extractVirtualAnalogTokens(virtualLeftX, virtualLeftY, virtualRightX, virtualRightY).forEach { token ->
                gameCompanionViewModel.feedCapturedInputToken(token)
            }
            return
        }
        val previewGameId = gameCompanionViewModel.uiState.value
            .takeIf { it.isLivePreviewOpen }?.previewGame?.id
        if (previewGameId != null) {
            if (gameCompanionViewModel.dispatchLiveSpeedrunAnalogAxes(
                    gameId = previewGameId,
                    leftX = virtualLeftX,
                    leftY = virtualLeftY,
                    rightX = virtualRightX,
                    rightY = virtualRightY
                )
            ) {
                return
            }
        }
        if (settingsViewModel.controllerTesterState.value.isCapturing) {
            settingsViewModel.onControllerTestStickAxes(
                leftX = virtualLeftX,
                leftY = virtualLeftY,
                rightX = virtualRightX,
                rightY = virtualRightY
            )
            return
        }
        val s = settingsViewModel.settings.value
        controllerMotionEngine.onAxesChanged(
            leftX = virtualLeftX,
            leftY = virtualLeftY,
            hatX = 0f,
            hatY = 0f,
            lTrigger = virtualLTrigger,
            rTrigger = virtualRTrigger,
            rightX = virtualRightX,
            rightY = virtualRightY,
            deadzone = s.analogDeadzone,
            smoothRampEnabled = s.smoothRepeatScroll,
            isDualScreenCompanionVisible = isCompanionActivelyScrollable(),
            isGameGridActive = isPrimaryPageNavLocked()
        )
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        val isJoystick = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        if (isJoystick && ev.action == MotionEvent.ACTION_MOVE && currentFocus !is EditText) {
            val leftX = ev.getAxisValue(MotionEvent.AXIS_X)
            val leftY = ev.getAxisValue(MotionEvent.AXIS_Y)
            val rightX = ev.getAxisValue(MotionEvent.AXIS_Z)
            val rightY = ev.getAxisValue(MotionEvent.AXIS_RZ)
            if (gameCompanionViewModel.isCapturingShortcut) {
                SpeedrunShortcutMatcher.extractAnalogDirectionFromMotion(ev).forEach { token ->
                    gameCompanionViewModel.feedCapturedInputToken(token)
                }
                return true
            }
            val previewGameId = gameCompanionViewModel.uiState.value
                .takeIf { it.isLivePreviewOpen }?.previewGame?.id
            if (previewGameId != null && gameCompanionViewModel.dispatchLiveSpeedrunAnalogAxes(
                    gameId = previewGameId,
                    leftX = leftX,
                    leftY = leftY,
                    rightX = rightX,
                    rightY = rightY
                )
            ) {
                return true
            }
            if (settingsViewModel.controllerTesterState.value.isCapturing) {
                settingsViewModel.onControllerTestStickAxes(leftX, leftY, rightX, rightY)
                return true
            }
            val s = settingsViewModel.settings.value
            val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val lTrigger = maxOf(
                ev.getAxisValue(MotionEvent.AXIS_LTRIGGER),
                ev.getAxisValue(MotionEvent.AXIS_BRAKE)
            )
            val rTrigger = maxOf(
                ev.getAxisValue(MotionEvent.AXIS_RTRIGGER),
                ev.getAxisValue(MotionEvent.AXIS_GAS)
            )
            val isDualVisible = isCompanionActivelyScrollable()

            val handled = controllerMotionEngine.onAxesChanged(
                leftX = leftX,
                leftY = leftY,
                hatX = hatX,
                hatY = hatY,
                lTrigger = lTrigger,
                rTrigger = rTrigger,
                rightX = rightX,
                rightY = rightY,
                deadzone = s.analogDeadzone,
                smoothRampEnabled = s.smoothRepeatScroll,
                isDualScreenCompanionVisible = isDualVisible,
                isGameGridActive = isPrimaryPageNavLocked()
            )
            if (handled) {
                shellViewModel.onUserActivityForCornerPrompts()
            }
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return handleKeyEventInternal(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            buttonLayoutOverride = null,
            originalEvent = event
        )
    }

    @SuppressLint("RestrictedApi")
    private fun handleKeyEventInternal(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        buttonLayoutOverride: FaceButtonLayout?,
        originalEvent: KeyEvent?,
        syntheticKeyDispatcher: ((KeyEvent) -> Boolean)? = null
    ): Boolean {
        val currentTab = shellViewModel.currentTab.value
        val s = settingsViewModel.settings.value
        val effectiveButtonLayout = buttonLayoutOverride ?: s.buttonLayout
        val resolvedKeyCode = ControllerInputRouter.resolvePositionalKeyCode(
            keyCode = keyCode,
            device = originalEvent?.device,
            swapPhysicalAbSignals = s.swapPhysicalAbSignals
        )

        // Priority 1: Live press-to-bind capture inside Settings -> Game Companion -> Speedrun
        if (gameCompanionViewModel.isCapturingShortcut) {
            if (resolvedKeyCode == KeyEvent.KEYCODE_BACK || resolvedKeyCode == KeyEvent.KEYCODE_ESCAPE) {
                if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                    gameCompanionViewModel.cancelShortcutCapture()
                }
                return true
            }
            if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                gameCompanionViewModel.feedCapturedInputToken(SpeedrunInputToken.key(resolvedKeyCode))
            }
            return true
        }

        // Priority 2: Focused Companion Live Preview speedrun hotkeys (never steals emulator input)
        val previewGameId = gameCompanionViewModel.uiState.value
            .takeIf { it.isLivePreviewOpen }?.previewGame?.id
        if (previewGameId != null &&
            (action == KeyEvent.ACTION_DOWN || action == KeyEvent.ACTION_UP) &&
            gameCompanionViewModel.dispatchLiveSpeedrunKeyEvent(
                gameId = previewGameId,
                keyCode = resolvedKeyCode,
                action = action,
                repeatCount = repeatCount
            )
        ) {
            return true
        }

        val isPadCapturing = settingsViewModel.controllerTesterState.value.isCapturing
        val isNativeEditText = currentFocus is EditText
        val isAnyTextEditing = isNativeEditText ||
            shellViewModel.isSettingsTextEditing.value ||
            shellViewModel.isCompanionSearchEditing.value

        // Allow gamepad Back (Nintendo/AYN physical South / Xbox physical East / Android Back) to exit
        // an active Settings, Login, or Search text field cleanly and restore controller cursor focus.
        val isGamepadMappedBack = resolvedKeyCode == KeyEvent.KEYCODE_BACK ||
            (resolvedKeyCode == KeyEvent.KEYCODE_BUTTON_A && effectiveButtonLayout.isNintendoLike) ||
            (resolvedKeyCode == KeyEvent.KEYCODE_BUTTON_B && effectiveButtonLayout == FaceButtonLayout.XBOX)
        if (!isPadCapturing && isAnyTextEditing && isGamepadMappedBack) {
            if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                currentFocus?.clearFocus()
                WindowCompat.getInsetsController(window, window.decorView)
                    .hide(WindowInsetsCompat.Type.ime())
                shellViewModel.setSettingsTextEditing(false)
                shellViewModel.setCompanionSearchEditing(false)
                UiSoundEngine.play(UiSoundEffect.BACK, s.uiSoundsEnabled)
            }
            return true
        }

        val emuManagerOpen = isEmulatorManagerOpen()
        val gameGridOpen = isGameGridActive()
        val settingsTabOpen = isSettingsTabOpen()
        val primaryNavLocked = isPrimaryPageNavLocked()
        val settingsNavLocked = isSettingsNavLocked()
        val quickBladeOpen = shellViewModel.isQuickSettingsBladeOpen.value
        val whatsNewOpen = settingsViewModel.activeWhatsNewSplash.value != null
        val onboardingOpen = settingsViewModel.onboardingState.value.isActive
        val pageShortcutsEnabled = !onboardingOpen && !hasActiveModal() && !quickBladeOpen && !whatsNewOpen && currentTab in setOf(
            KoreTab.HOME,
            KoreTab.LOCAL_LIBRARY,
            KoreTab.ANDROID_APPS,
            KoreTab.CLOUD_LIBRARY,
            KoreTab.RETRO_ACHIEVEMENTS,
            KoreTab.DOWNLOADS
        )

        if (isAnyTextEditing || isPadCapturing) {
            tapHoldTracker.cancelAll()
        }

        if (!isAnyTextEditing && !isPadCapturing &&
            (action == KeyEvent.ACTION_DOWN || action == KeyEvent.ACTION_UP)
        ) {
            val dpadDir = ControllerInputRouter.keyCodeToNavDirection(resolvedKeyCode)
            val isRelevantGamepadKey = dpadDir != null ||
                ControllerKeyCatalog.isTestableGamepadKey(resolvedKeyCode) ||
                KeyEvent.isGamepadButton(resolvedKeyCode) ||
                resolvedKeyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                resolvedKeyCode == KeyEvent.KEYCODE_ENTER ||
                resolvedKeyCode == KeyEvent.KEYCODE_BACK
            if (isRelevantGamepadKey) {
                shellViewModel.onUserActivityForCornerPrompts()
            }
            if (action == KeyEvent.ACTION_DOWN) {
                if (dpadDir != null) {
                    shellViewModel.onControllerDirectionalInput(s.landscapeTopBarMode)
                } else if (
                    resolvedKeyCode != KeyEvent.KEYCODE_BUTTON_L2 &&
                    resolvedKeyCode != KeyEvent.KEYCODE_BUTTON_R2 &&
                    isRelevantGamepadKey
                ) {
                    shellViewModel.onControllerOtherButtonInput(s.landscapeTopBarMode)
                }
            }
        }

        val semanticButtonForX = if (effectiveButtonLayout.isNintendoLike) {
            TapHoldButton.SEMANTIC_Y
        } else {
            TapHoldButton.SEMANTIC_X
        }
        val semanticButtonForY = if (effectiveButtonLayout.isNintendoLike) {
            TapHoldButton.SEMANTIC_X
        } else {
            TapHoldButton.SEMANTIC_Y
        }

        val decision = ControllerInputRouter.routeKeyEvent(
            keyCode = resolvedKeyCode,
            action = action,
            repeatCount = repeatCount,
            currentTab = currentTab,
            isPadTestCapturing = isPadCapturing,
            isTextEditing = isAnyTextEditing,
            buttonLayout = effectiveButtonLayout,
            onPadTestKey = settingsViewModel::onControllerTestKeyEvent,
            onCycleTab = { delta ->
                when {
                    onboardingOpen && !isAnyTextEditing &&
                        settingsViewModel.onboardingState.value.activeAccountModal == OnboardingAccountModal.NONE &&
                        !settingsViewModel.onboardingState.value.showSkipConfirmDialog -> {
                        val obBefore = settingsViewModel.onboardingState.value.currentStep
                        settingsViewModel.stepOnboarding(delta)
                        val obAfter = settingsViewModel.onboardingState.value.currentStep
                        if (obAfter == obBefore) {
                            HapticHelper.performBoundaryThud(this, s.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, s.uiSoundsEnabled)
                        } else {
                            HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
                        }
                    }
                    onboardingOpen -> {
                        HapticHelper.performBoundaryThud(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, s.uiSoundsEnabled)
                    }
                    isEmulatorPickerTriggerActive() -> {
                        HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
                        shellViewModel.emitLetterJump(delta)
                    }
                    emuManagerOpen -> {
                        HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
                        shellViewModel.cycleEmulatorManagerFilter(delta)
                    }
                    settingsTabOpen &&
                        shellViewModel.settingsFocusZone.value == SettingsFocusZone.CATEGORY_CONTENT &&
                        shellViewModel.activeSettingsCategory.value == SettingsCategory.GAME_COMPANION -> {
                        val hitBoundary = shellViewModel.cycleCompanionSettingsCategory(delta)
                        if (hitBoundary) {
                            HapticHelper.performBoundaryThud(this, s.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, s.uiSoundsEnabled)
                        } else {
                            HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
                        }
                    }
                    settingsTabOpen && !hasActiveModal() -> {
                        HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
                        shellViewModel.cycleSettingsCategory(delta)
                    }
                    isGameGridActive() || isAndroidAppsGridActive() -> {
                        HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
                        shellViewModel.emitLetterJump(delta)
                    }
                    !hasActiveModal() && currentTab in setOf(
                        KoreTab.LOCAL_LIBRARY,
                        KoreTab.CLOUD_LIBRARY,
                        KoreTab.RETRO_ACHIEVEMENTS,
                        KoreTab.DOWNLOADS
                    ) -> {
                        HapticHelper.performFocusTick(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, s.uiSoundsEnabled)
                        shellViewModel.emitGridNavEvent(
                            if (delta < 0) GridNavEvent.PAGE_UP else GridNavEvent.PAGE_DOWN
                        )
                    }
                    else -> {
                        HapticHelper.performBoundaryThud(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, s.uiSoundsEnabled)
                    }
                }
            },
            onBackAction = ::handleUnifiedBackAction,
            isEmulatorManagerOpen = emuManagerOpen,
            isGameGridOpen = gameGridOpen || isAndroidAppsGridActive() || isEmulatorPickerTriggerActive(),
            isSettingsTabOpen = settingsTabOpen,
            isGridNavLocked = onboardingOpen || whatsNewOpen || quickBladeOpen || primaryNavLocked || settingsNavLocked,
            isQuickBladeOpen = onboardingOpen || quickBladeOpen || whatsNewOpen,
            onGridDpadDown = { dir ->
                controllerMotionEngine.onDigitalDpadDown(dir, s.smoothRepeatScroll)
            },
            onGridDpadUp = { dir ->
                controllerMotionEngine.onDigitalDpadUp(dir)
            },
            onGridConfirm = {
                HapticHelper.performConfirmClick(this, s.focusHapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                when {
                    onboardingOpen -> shellViewModel.emitOnboardingNavEvent(GridNavEvent.CONFIRM)
                    whatsNewOpen -> shellViewModel.emitWhatsNewNavEvent(GridNavEvent.CONFIRM)
                    quickBladeOpen -> shellViewModel.emitBladeNavEvent(GridNavEvent.CONFIRM)
                    settingsNavLocked -> shellViewModel.emitSettingsNavEvent(GridNavEvent.CONFIRM)
                    else -> shellViewModel.emitGridNavEvent(GridNavEvent.CONFIRM)
                }
            },
            onTriggerL2 = ::handleTriggerL2,
            onTriggerR2 = ::handleTriggerR2,
            onTriggerKey = { isLeft, isDown ->
                controllerMotionEngine.onDigitalTrigger(isLeft = isLeft, isDown = isDown)
            },
            onButtonX = { tapHoldTracker.onButtonDown(semanticButtonForX) },
            onButtonXUp = { tapHoldTracker.onButtonUp(semanticButtonForX) },
            onButtonY = { tapHoldTracker.onButtonDown(semanticButtonForY) },
            onButtonYUp = { tapHoldTracker.onButtonUp(semanticButtonForY) },
            onButtonStart = { tapHoldTracker.onButtonDown(TapHoldButton.START) },
            onButtonStartUp = { tapHoldTracker.onButtonUp(TapHoldButton.START) },
            onButtonSelect = {
                if (!onboardingOpen && !hasActiveModal() && (currentTab == KoreTab.HOME || currentTab == KoreTab.LOCAL_LIBRARY)) {
                    val pick = libraryViewModel.pickRandomGame()
                    if (pick != null) {
                        HapticHelper.performConfirmClick(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                        shellViewModel.openSurpriseMeDialog(pick.id)
                    } else {
                        HapticHelper.performBoundaryThud(this, s.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, s.uiSoundsEnabled)
                    }
                }
            },
            isPageActionShortcutsEnabled = pageShortcutsEnabled,
            onHomeKey = ::jumpToHomePage
        )

        val dispatchSynthetic: (KeyEvent) -> Boolean = { synthetic ->
            when {
                syntheticKeyDispatcher != null -> syntheticKeyDispatcher(synthetic)
                dualScreenController?.dispatchSyntheticKeyToPresentationIfFocused(synthetic) == true -> true
                else -> super.dispatchKeyEvent(synthetic)
            }
        }

        return when (decision) {
            ControllerRouteDecision.Consumed -> true
            ControllerRouteDecision.SynthesizeConfirm -> {
                HapticHelper.performConfirmClick(this, s.focusHapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.CONFIRM, s.uiSoundsEnabled)
                val now = originalEvent?.eventTime ?: android.os.SystemClock.uptimeMillis()
                val downTime = originalEvent?.downTime ?: now
                dispatchSynthetic(
                    KeyEvent(downTime, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 0)
                )
                dispatchSynthetic(
                    KeyEvent(downTime, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER, 0)
                )
                true
            }
            ControllerRouteDecision.PassThrough -> {
                if (originalEvent != null) {
                    if (syntheticKeyDispatcher != null) {
                        syntheticKeyDispatcher(originalEvent)
                    } else {
                        super.dispatchKeyEvent(originalEvent)
                    }
                } else {
                    val now = android.os.SystemClock.uptimeMillis()
                    val syntheticKeyCode = if (resolvedKeyCode == KeyEvent.KEYCODE_BUTTON_A) {
                        KeyEvent.KEYCODE_DPAD_CENTER
                    } else {
                        resolvedKeyCode
                    }
                    dispatchSynthetic(KeyEvent(now, now, action, syntheticKeyCode, 0))
                }
            }
        }
    }
}
