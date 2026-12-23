package com.example.ui.dualscreen

import android.app.Presentation
import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.system.AppRefreshRate
import com.example.system.ImmersiveModeController
import com.example.system.RefreshRateController

/**
 * Renders KoreDS's secondary display window on the AYN Thor's 3.92" secondary AMOLED screen
 * via Android's DisplayManager Presentation API, supporting optional focusability when screens
 * are swapped in Settings and cleanly releasing the window whenever a DS/3DS emulator launches.
 */
class SecondaryScreenPresentation(
    outerContext: Context,
    display: Display,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
    private var allowFocus: Boolean = false,
    private val targetRefreshRate: AppRefreshRate = AppRefreshRate.HZ_60,
    private val immersiveMode: Boolean = true,
    private val onForwardKeyEvent: ((KeyEvent, (KeyEvent) -> Boolean) -> Boolean)? = null,
    private val onForwardMotionEvent: ((MotionEvent) -> Boolean)? = null,
    private val onSecondaryNonTextTouchUp: (() -> Unit)? = null,
    private val content: @Composable () -> Unit
) : Presentation(outerContext, display) {

    private var dispatchingSyntheticKey: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        updateWindowFlags(allowFocus)
        updateRefreshRate(targetRefreshRate)
        updateImmersiveMode(immersiveMode)

        window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(lifecycleOwner)
            decor.setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            decor.setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
        }

        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(viewModelStoreOwner)
            setViewTreeSavedStateRegistryOwner(savedStateRegistryOwner)
            setContent {
                content()
            }
        }
        setContentView(composeView)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!dispatchingSyntheticKey && onForwardKeyEvent != null) {
            return onForwardKeyEvent.invoke(event) { synthetic ->
                dispatchSyntheticKeyEvent(synthetic)
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (onForwardMotionEvent != null && onForwardMotionEvent.invoke(event)) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val handled = super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_UP && !allowFocus) {
            onSecondaryNonTextTouchUp?.invoke()
        }
        return handled
    }

    fun dispatchSyntheticKeyEvent(event: KeyEvent): Boolean {
        dispatchingSyntheticKey = true
        return try {
            super.dispatchKeyEvent(event)
        } finally {
            dispatchingSyntheticKey = false
        }
    }

    fun updateWindowFlags(allowFocus: Boolean) {
        this.allowFocus = allowFocus
        val win = window ?: return
        if (allowFocus) {
            // Allow touch, IME text input, and gamepad focus when the Main App Shell & Settings
            // are intentionally swapped onto the secondary display.
            win.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        } else {
            // Default dual-screen mode: keep gamepad/D-pad window focus on the primary top display.
            win.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        }
    }

    fun updateRefreshRate(rate: AppRefreshRate) {
        RefreshRateController.applyToWindow(
            window = window,
            targetRate = rate,
            explicitDisplay = display
        )
    }

    fun updateImmersiveMode(enabled: Boolean) {
        window?.let { ImmersiveModeController.applyToWindow(it, enabled) }
    }
}

/**
 * Independent lifecycle owner used strictly while KoreDS renders its optional persistent
 * secondary-display overlay during single-screen games (GBA, PS2, PSP, etc.) so Compose
 * continues updating media controls, RetroAchievements, and downloads while MainActivity is stopped.
 */
private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    fun start() {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun stop() {
        runCatching {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }
}

class DualScreenController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
    private val onSecondaryConnectionChanged: (Boolean) -> Unit,
    private val onOverlayActiveChanged: (Boolean) -> Unit = {},
    private val onManualSleepChanged: (Boolean) -> Unit = {},
    private val onForwardKeyEvent: ((KeyEvent, (KeyEvent) -> Boolean) -> Boolean)? = null,
    private val onForwardMotionEvent: ((MotionEvent) -> Boolean)? = null,
    private val onSecondaryNonTextTouchUp: (() -> Unit)? = null,
    private val secondaryContent: @Composable () -> Unit,
    private val overlayContent: @Composable () -> Unit = secondaryContent
) {
    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activePresentation: SecondaryScreenPresentation? = null
    private var activeOverlayView: ComposeView? = null
    private var activeOverlayWindowManager: WindowManager? = null
    private var activeOverlayParams: WindowManager.LayoutParams? = null
    private var activeOverlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var activeOverlayDisplayId: Int? = null
    private var isOverlayMinimizedToPill: Boolean = false
    private var listenerRegistered = false
    private var keepOverlayDuringBackground = false
    private var dualScreenPresentationAllowed = true
    private var manualSleepActive = false
    private var secondaryFocusable = false
    private var targetRefreshRate: AppRefreshRate = AppRefreshRate.HZ_60
    private var immersiveMode: Boolean = true

    private val retrySyncRunnable = Runnable {
        if (!keepOverlayDuringBackground) {
            syncPresentation(forceReattach = false)
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            if (!keepOverlayDuringBackground) syncPresentation(forceReattach = false)
        }

        override fun onDisplayRemoved(displayId: Int) {
            if (activeOverlayDisplayId == displayId) {
                releaseOverlay()
            }
            if (!keepOverlayDuringBackground) syncPresentation(forceReattach = false)
        }

        override fun onDisplayChanged(displayId: Int) {
            if (activePresentation?.display?.displayId == displayId &&
                activePresentation?.display?.isValid == false
            ) {
                releasePresentation()
                if (!keepOverlayDuringBackground) syncPresentation(forceReattach = true)
            }
        }
    }

    fun start() {
        keepOverlayDuringBackground = false
        if (!listenerRegistered) {
            displayManager.registerDisplayListener(displayListener, mainHandler)
            listenerRegistered = true
        }
        reclaimSecondaryDisplay()
    }

    /**
     * Controls whether KoreDS is permitted to attach a hardware secondary Presentation window
     * (disabled when the user explicitly selects Single-Screen mode in Settings).
     */
    fun setDualScreenPresentationAllowed(allowed: Boolean) {
        if (dualScreenPresentationAllowed == allowed) return
        dualScreenPresentationAllowed = allowed
        if (!allowed) {
            mainHandler.removeCallbacks(retrySyncRunnable)
            keepOverlayDuringBackground = false
            releasePresentation()
            releaseOverlay()
            onSecondaryConnectionChanged(findSecondaryDisplay() != null)
        } else if (listenerRegistered && !keepOverlayDuringBackground) {
            syncPresentation(forceReattach = false)
        }
    }

    /**
     * Updates whether the secondary Presentation window accepts focus (true when swapped so the
     * user can interact with Library & Settings on the secondary display).
     */
    fun setSecondaryFocusable(focusable: Boolean) {
        secondaryFocusable = focusable
        activePresentation?.updateWindowFlags(focusable)
    }

    /**
     * Updates the preferred refresh rate applied to the secondary display Presentation window.
     */
    fun setTargetRefreshRate(rate: AppRefreshRate) {
        targetRefreshRate = rate
        activePresentation?.updateRefreshRate(rate)
    }

    fun setImmersiveMode(enabled: Boolean) {
        immersiveMode = enabled
        activePresentation?.updateImmersiveMode(enabled)
    }

    fun getSecondaryDisplayId(): Int? =
        activeOverlayDisplayId ?: activePresentation?.display?.displayId ?: findSecondaryDisplay()?.displayId

    /**
     * Temporarily unlocks IME/text focus on the persistent Screen 2 overlay when the player taps
     * a text input (Notes, Walkthrough search, Split rename), then restores FLAG_NOT_FOCUSABLE
     * so gamepad inputs remain locked to Screen 1's emulator.
     */
    fun setOverlayImeFocusable(focusable: Boolean) {
        val view = activeOverlayView ?: return
        val wm = activeOverlayWindowManager ?: return
        val params = activeOverlayParams ?: return
        if (isOverlayMinimizedToPill) return
        val nextFlags = if (focusable) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (nextFlags != params.flags) {
            params.flags = nextFlags
            runCatching { wm.updateViewLayout(view, params) }
        }
    }

    /**
     * Minimizes the persistent Screen 2 overlay into a tiny edge return pill when launching a
     * pinned app or browser onto Screen 2, or restores full-screen Game Companion coverage on tap.
     */
    fun setOverlayMinimizedToEdgePill(minimized: Boolean, alignLeft: Boolean = false) {
        isOverlayMinimizedToPill = minimized
        val view = activeOverlayView ?: return
        val wm = activeOverlayWindowManager ?: return
        val params = activeOverlayParams ?: return
        if (minimized) {
            params.width = WindowManager.LayoutParams.WRAP_CONTENT
            params.height = WindowManager.LayoutParams.WRAP_CONTENT
            params.gravity = (if (alignLeft) Gravity.START else Gravity.END) or Gravity.CENTER_VERTICAL
            params.format = PixelFormat.TRANSLUCENT
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        } else {
            params.width = WindowManager.LayoutParams.MATCH_PARENT
            params.height = WindowManager.LayoutParams.MATCH_PARENT
            params.gravity = Gravity.TOP or Gravity.START
            params.format = PixelFormat.OPAQUE
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
        }
        runCatching { wm.updateViewLayout(view, params) }
    }

    fun dispatchSyntheticKeyToPresentationIfFocused(event: KeyEvent): Boolean {
        val presentation = activePresentation
        if (secondaryFocusable && presentation != null && presentation.isShowing) {
            return presentation.dispatchSyntheticKeyEvent(event)
        }
        return false
    }

    /**
     * Quick manual Sleep / Reclaim toggle from the Companion header so the user can release
     * the secondary AMOLED display immediately without entering Settings.
     */
    fun setManualSleep(sleeping: Boolean) {
        if (manualSleepActive == sleeping) return
        manualSleepActive = sleeping
        onManualSleepChanged(sleeping)
        if (sleeping) {
            mainHandler.removeCallbacks(retrySyncRunnable)
            keepOverlayDuringBackground = false
            releasePresentation()
            releaseOverlay()
        } else {
            reclaimSecondaryDisplay()
        }
    }

    fun toggleManualSleep() {
        setManualSleep(!manualSleepActive)
    }

    /**
     * Called on Home press (onNewIntent), onResume, and onWindowFocusChanged to reliably
     * reclaim the secondary AMOLED panel after an emulator closes or clamshell lid reopens.
     */
    fun reclaimSecondaryDisplay() {
        keepOverlayDuringBackground = false
        releaseOverlay()
        if (manualSleepActive) {
            onSecondaryConnectionChanged(findSecondaryDisplay() != null)
            return
        }
        syncPresentation(forceReattach = false)
        if (dualScreenPresentationAllowed) {
            mainHandler.removeCallbacks(retrySyncRunnable)
            mainHandler.postDelayed(retrySyncRunnable, 260L)
            mainHandler.postDelayed(retrySyncRunnable, 750L)
        }
    }

    /**
     * Decides whether to release the 2nd screen completely (always for DS/3DS/Wii U, Single-Screen
     * mode, or when overlay is disabled) or hand off smoothly to a persistent secondary-display
     * overlay for single-screen emulators/games.
     */
    fun prepareForGameLaunch(
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean? = null
    ) {
        mainHandler.removeCallbacks(retrySyncRunnable)
        val releaseSecondScreen = forceReleaseSecondScreen ?: isDualScreenConsole(consoleSlug)
        val shouldKeepOverlay = dualScreenPresentationAllowed &&
            allowPersistentOverlay &&
            !releaseSecondScreen &&
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false) &&
            findSecondaryDisplay() != null

        if (shouldKeepOverlay) {
            keepOverlayDuringBackground = true
            releasePresentation()
            attachPersistentOverlay()
        } else {
            keepOverlayDuringBackground = false
            releasePresentation()
            releaseOverlay()
        }
    }

    fun onHostStopped() {
        mainHandler.removeCallbacks(retrySyncRunnable)
        releasePresentation()
        if (!keepOverlayDuringBackground) {
            releaseOverlay()
        }
    }

    fun releasePresentation() {
        runCatching {
            activePresentation?.dismiss()
        }
        activePresentation = null
    }

    fun releaseOverlay() {
        activeOverlayView?.let { view ->
            runCatching { activeOverlayWindowManager?.removeViewImmediate(view) }
        }
        activeOverlayLifecycleOwner?.stop()
        activeOverlayView = null
        activeOverlayWindowManager = null
        activeOverlayParams = null
        activeOverlayLifecycleOwner = null
        activeOverlayDisplayId = null
        isOverlayMinimizedToPill = false
        onOverlayActiveChanged(false)
    }

    fun stop() {
        mainHandler.removeCallbacks(retrySyncRunnable)
        keepOverlayDuringBackground = false
        if (listenerRegistered) {
            runCatching { displayManager.unregisterDisplayListener(displayListener) }
            listenerRegistered = false
        }
        releasePresentation()
        releaseOverlay()
    }

    fun findSecondaryDisplay(): Display? {
        val presentationDisplays = runCatching {
            displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
                .filter { it.displayId != Display.DEFAULT_DISPLAY && it.isValid }
        }.getOrDefault(emptyList())
        if (presentationDisplays.isNotEmpty()) {
            return presentationDisplays.first()
        }

        // Fallback for handheld firmware where secondary built-in panel omits PRESENTATION flag
        return runCatching {
            displayManager.displays.firstOrNull { display ->
                display.displayId != Display.DEFAULT_DISPLAY &&
                    display.isValid &&
                    display.state != Display.STATE_OFF
            }
        }.getOrNull()
    }

    fun syncPresentation(forceReattach: Boolean = false) {
        val targetDisplay = findSecondaryDisplay()
        onSecondaryConnectionChanged(targetDisplay != null)

        if (!dualScreenPresentationAllowed || manualSleepActive || targetDisplay == null) {
            releasePresentation()
            return
        }

        if (!forceReattach &&
            activePresentation?.display?.displayId == targetDisplay.displayId &&
            activePresentation?.isShowing == true
        ) {
            activePresentation?.updateWindowFlags(secondaryFocusable)
            activePresentation?.updateRefreshRate(targetRefreshRate)
            activePresentation?.updateImmersiveMode(immersiveMode)
            return
        }

        releasePresentation()
        runCatching {
            activePresentation = SecondaryScreenPresentation(
                outerContext = context,
                display = targetDisplay,
                lifecycleOwner = lifecycleOwner,
                viewModelStoreOwner = viewModelStoreOwner,
                savedStateRegistryOwner = savedStateRegistryOwner,
                allowFocus = secondaryFocusable,
                targetRefreshRate = targetRefreshRate,
                immersiveMode = immersiveMode,
                onForwardKeyEvent = onForwardKeyEvent,
                onForwardMotionEvent = onForwardMotionEvent,
                onSecondaryNonTextTouchUp = onSecondaryNonTextTouchUp,
                content = secondaryContent
            ).also { it.show() }
        }
    }

    private fun attachPersistentOverlay() {
        val targetDisplay = findSecondaryDisplay() ?: return
        if (activeOverlayView != null && activeOverlayDisplayId == targetDisplay.displayId) {
            return
        }
        releaseOverlay()

        runCatching {
            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val displayContext = context.applicationContext.createDisplayContext(targetDisplay)
            val windowContext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                displayContext.createWindowContext(overlayType, null)
            } else {
                displayContext
            }
            val windowManager = windowContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager

            val owner = OverlayLifecycleOwner().apply { start() }
            val composeView = ComposeView(windowContext).apply {
                setViewTreeLifecycleOwner(owner)
                setViewTreeViewModelStoreOwner(viewModelStoreOwner)
                setViewTreeSavedStateRegistryOwner(owner)
                setContent {
                    overlayContent()
                }
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.OPAQUE
            ).apply {
                gravity = Gravity.TOP or Gravity.START
            }

            windowManager.addView(composeView, params)
            activeOverlayWindowManager = windowManager
            activeOverlayParams = params
            activeOverlayLifecycleOwner = owner
            activeOverlayView = composeView
            activeOverlayDisplayId = targetDisplay.displayId
            isOverlayMinimizedToPill = false
            onOverlayActiveChanged(true)
        }.onFailure {
            releaseOverlay()
        }
    }

    companion object {
        private val DUAL_SCREEN_CONSOLES = setOf("nds", "3ds", "wiiu")

        fun isDualScreenConsole(consoleSlug: String): Boolean {
            return DUAL_SCREEN_CONSOLES.contains(consoleSlug.lowercase())
        }
    }
}
