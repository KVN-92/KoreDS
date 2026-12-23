package com.example.ui.dualscreen

import android.app.ActivityOptions
import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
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
import com.example.SecondaryHomeActivity
import com.example.system.AppRefreshRate
import com.example.system.ImmersiveModeController
import com.example.system.RefreshRateController
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Renders KoreDS's secondary display window on the AYN Thor's 3.92" secondary AMOLED screen
 * via Android's DisplayManager Presentation API, supporting optional focusability when screens
 * are swapped in Settings, per-window brightness override, and cleanly releasing the window
 * whenever a DS/3DS emulator launches.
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
    private val initialWindowBrightness: Float = DualScreenBrightnessMath.BRIGHTNESS_OVERRIDE_NONE,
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
        updateWindowBrightness(initialWindowBrightness)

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
            win.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        } else {
            win.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        }
    }

    fun updateWindowBrightness(brightness: Float) {
        val win = window ?: return
        val lp = win.attributes
        if (lp.screenBrightness != brightness) {
            lp.screenBrightness = brightness
            win.attributes = lp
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
 * secondary-display overlay during single-screen games (GBA, PS2, PSP, etc.) or foreground
 * fallback overlay if DisplayManager Presentation transiently fails to attach.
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

    private val secondaryOledDimAlphaFlow = MutableStateFlow(0f)
    private var secondaryWindowBrightness: Float = DualScreenBrightnessMath.BRIGHTNESS_OVERRIDE_NONE

    private var activePresentation: SecondaryScreenPresentation? = null
    private var dismissingIntentionally: Boolean = false
    private var activeOverlayView: ComposeView? = null
    private var activeOverlayWindowManager: WindowManager? = null
    private var activeOverlayParams: WindowManager.LayoutParams? = null
    private var activeOverlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var activeOverlayDisplayId: Int? = null
    private var isForegroundFallbackOverlay: Boolean = false
    private var isOverlayMinimizedToPill: Boolean = false
    private var listenerRegistered = false
    private var isHostResumed = false
    private var keepOverlayDuringBackground = false
    private var dualScreenPresentationAllowed = true
    private var manualSleepActive = false
    private var secondaryFocusable = false
    private var targetRefreshRate: AppRefreshRate = AppRefreshRate.HZ_60
    private var immersiveMode: Boolean = true

    private val retryRunnables = mutableListOf<Runnable>()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            if (!keepOverlayDuringBackground && isHostResumed) {
                reclaimSecondaryDisplay(
                    forceReattach = true,
                    wakeFromSleep = false,
                    ensureSecondaryHomeTop = false
                )
            }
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
                if (!keepOverlayDuringBackground && isHostResumed) {
                    syncPresentation(forceReattach = true)
                }
                return
            }
            if (displayId != Display.DEFAULT_DISPLAY &&
                isHostResumed &&
                !keepOverlayDuringBackground &&
                dualScreenPresentationAllowed &&
                !manualSleepActive
            ) {
                val presentationHealthy = activePresentation?.isShowing == true &&
                    activePresentation?.display?.isValid == true
                if (!presentationHealthy && !isForegroundFallbackOverlay) {
                    reclaimSecondaryDisplay(
                        forceReattach = true,
                        wakeFromSleep = false,
                        ensureSecondaryHomeTop = false
                    )
                }
            }
        }
    }

    fun start(ensureSecondaryHomeTop: Boolean = true) {
        isHostResumed = true
        DualScreenSessionBridge.isMainActivityResumed = true
        keepOverlayDuringBackground = false
        if (!listenerRegistered) {
            displayManager.registerDisplayListener(displayListener, mainHandler)
            listenerRegistered = true
        }
        reclaimSecondaryDisplay(
            forceReattach = false,
            wakeFromSleep = false,
            ensureSecondaryHomeTop = ensureSecondaryHomeTop
        )
    }

    fun onHostPaused() {
        isHostResumed = false
        DualScreenSessionBridge.isMainActivityResumed = false
    }

    fun setDualScreenPresentationAllowed(allowed: Boolean) {
        if (dualScreenPresentationAllowed == allowed) return
        dualScreenPresentationAllowed = allowed
        if (!allowed) {
            cancelRetries()
            keepOverlayDuringBackground = false
            releasePresentation()
            releaseOverlay()
            onSecondaryConnectionChanged(findSecondaryDisplay() != null)
        } else if (listenerRegistered && !keepOverlayDuringBackground && isHostResumed) {
            syncPresentation(forceReattach = false)
        }
    }

    fun setSecondaryFocusable(focusable: Boolean) {
        secondaryFocusable = focusable
        activePresentation?.updateWindowFlags(focusable)
    }

    fun setTargetRefreshRate(rate: AppRefreshRate) {
        targetRefreshRate = rate
        activePresentation?.updateRefreshRate(rate)
    }

    fun setImmersiveMode(enabled: Boolean) {
        immersiveMode = enabled
        activePresentation?.updateImmersiveMode(enabled)
    }

    fun setSecondaryBrightness(windowBrightness: Float, oledDimAlpha: Float) {
        secondaryWindowBrightness = windowBrightness
        val clampedDim = oledDimAlpha.coerceIn(0f, DualScreenBrightnessMath.MAX_OLED_DIM_ALPHA)
        secondaryOledDimAlphaFlow.value = clampedDim
        activePresentation?.updateWindowBrightness(windowBrightness)
        val view = activeOverlayView
        val wm = activeOverlayWindowManager
        val params = activeOverlayParams
        if (view != null && wm != null && params != null && params.screenBrightness != windowBrightness) {
            params.screenBrightness = windowBrightness
            runCatching { wm.updateViewLayout(view, params) }
        }
        DualScreenSessionBridge.notifySecondaryBrightness(windowBrightness, clampedDim)
    }

    fun getSecondaryDisplayId(): Int? =
        activeOverlayDisplayId ?: activePresentation?.display?.displayId ?: findSecondaryDisplay()?.displayId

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

    fun setManualSleep(sleeping: Boolean) {
        if (manualSleepActive == sleeping) return
        manualSleepActive = sleeping
        onManualSleepChanged(sleeping)
        if (sleeping) {
            DualScreenSessionBridge.suppressSecondaryHomeAutoLaunch = true
            cancelRetries()
            keepOverlayDuringBackground = false
            releasePresentation()
            releaseOverlay()
            DualScreenSessionBridge.onSendSecondaryHomeToBack?.invoke()
        } else {
            DualScreenSessionBridge.suppressSecondaryHomeAutoLaunch = false
            reclaimSecondaryDisplay(
                forceReattach = true,
                wakeFromSleep = true,
                ensureSecondaryHomeTop = true
            )
        }
    }

    fun toggleManualSleep() {
        setManualSleep(!manualSleepActive)
    }

    /**
     * Reclaims the secondary AMOLED panel with a 4-stage retry ladder (`150/450/950/1600ms`),
     * optionally waking manual sleep, ensuring `SecondaryHomeActivity` anchors Display 1, and
     * falling back to a foreground `TYPE_APPLICATION_OVERLAY` on the final stage if
     * `Presentation.show()` still fails while overlay permission is granted.
     */
    fun reclaimSecondaryDisplay(
        forceReattach: Boolean = false,
        wakeFromSleep: Boolean = false,
        ensureSecondaryHomeTop: Boolean = false
    ) {
        keepOverlayDuringBackground = false
        if (ensureSecondaryHomeTop || wakeFromSleep) {
            DualScreenSessionBridge.suppressSecondaryHomeAutoLaunch = false
        }
        releaseOverlay()
        if (wakeFromSleep && manualSleepActive) {
            manualSleepActive = false
            onManualSleepChanged(false)
        }
        val targetDisplay = findSecondaryDisplay()
        if (manualSleepActive) {
            onSecondaryConnectionChanged(targetDisplay != null)
            return
        }
        if (ensureSecondaryHomeTop && targetDisplay != null) {
            launchSecondaryHomeIfNeeded(targetDisplay)
        }
        syncPresentation(forceReattach = forceReattach)
        if (dualScreenPresentationAllowed) {
            scheduleRetryLadder()
        }
    }

    private fun cancelRetries() {
        retryRunnables.forEach { mainHandler.removeCallbacks(it) }
        retryRunnables.clear()
    }

    private fun scheduleRetryLadder() {
        cancelRetries()
        RETRY_DELAYS_MS.forEachIndexed { idx, delayMs ->
            val isFinalStage = idx == RETRY_DELAYS_MS.lastIndex
            val runnable = Runnable {
                if (keepOverlayDuringBackground || !isHostResumed || !dualScreenPresentationAllowed || manualSleepActive) {
                    return@Runnable
                }
                val display = findSecondaryDisplay()
                if (display == null) {
                    onSecondaryConnectionChanged(false)
                    return@Runnable
                }
                val healthy = activePresentation?.display?.displayId == display.displayId &&
                    activePresentation?.isShowing == true &&
                    activePresentation?.display?.isValid == true
                if (!healthy) {
                    syncPresentation(forceReattach = true)
                    val stillUnhealthy = activePresentation?.isShowing != true
                    if (isFinalStage && stillUnhealthy && canDrawOverlays()) {
                        attachPersistentOverlay(renderPrimaryCompanionContent = true)
                    }
                }
            }
            retryRunnables.add(runnable)
            mainHandler.postDelayed(runnable, delayMs)
        }
    }

    private fun canDrawOverlays(): Boolean =
        runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    private fun launchSecondaryHomeIfNeeded(targetDisplay: Display) {
        val now = SystemClock.elapsedRealtime()
        if (!DualScreenSessionBridge.shouldLaunchSecondaryHome(
                nowMs = now,
                dualScreenAllowed = dualScreenPresentationAllowed,
                manualSleepActive = manualSleepActive,
                hasSecondaryDisplay = true
            )
        ) {
            return
        }
        DualScreenSessionBridge.recordSecondaryHomeLaunch(now)
        val intent = Intent(context, SecondaryHomeActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_SECONDARY_HOME)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        runCatching {
            val bundle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ActivityOptions.makeBasic()
                    .setLaunchDisplayId(targetDisplay.displayId)
                    .toBundle()
            } else {
                null
            }
            context.startActivity(intent, bundle)
        }
    }

    fun prepareForGameLaunch(
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean? = null
    ) {
        cancelRetries()
        DualScreenSessionBridge.suppressSecondaryHomeAutoLaunch = true
        val releaseSecondScreen = forceReleaseSecondScreen ?: isDualScreenConsole(consoleSlug)
        val shouldKeepOverlay = dualScreenPresentationAllowed &&
            allowPersistentOverlay &&
            !releaseSecondScreen &&
            canDrawOverlays() &&
            findSecondaryDisplay() != null

        if (shouldKeepOverlay) {
            keepOverlayDuringBackground = true
            releasePresentation()
            attachPersistentOverlay(renderPrimaryCompanionContent = false)
        } else {
            keepOverlayDuringBackground = false
            releasePresentation()
            releaseOverlay()
            DualScreenSessionBridge.onSendSecondaryHomeToBack?.invoke()
        }
    }

    fun onHostStopped() {
        isHostResumed = false
        DualScreenSessionBridge.isMainActivityResumed = false
        cancelRetries()
        releasePresentation()
        if (!keepOverlayDuringBackground) {
            releaseOverlay()
        }
    }

    fun releasePresentation() {
        val current = activePresentation
        activePresentation = null
        if (current != null) {
            dismissingIntentionally = true
            try {
                runCatching { current.dismiss() }
            } finally {
                dismissingIntentionally = false
            }
        }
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
        isForegroundFallbackOverlay = false
        isOverlayMinimizedToPill = false
        onOverlayActiveChanged(false)
    }

    fun stop() {
        isHostResumed = false
        DualScreenSessionBridge.isMainActivityResumed = false
        cancelRetries()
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

        return runCatching {
            displayManager.displays.firstOrNull { display ->
                display.displayId != Display.DEFAULT_DISPLAY &&
                    display.isValid &&
                    display.state != Display.STATE_OFF
            }
        }.getOrNull()
    }

    @Composable
    private fun DimmedSecondaryWrapper(inner: @Composable () -> Unit) {
        val dimAlpha by secondaryOledDimAlphaFlow.collectAsState()
        Box(modifier = Modifier.fillMaxSize()) {
            inner()
            if (dimAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .focusProperties { canFocus = false }
                        .background(Color.Black.copy(alpha = dimAlpha))
                )
            }
        }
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
            activePresentation?.updateWindowBrightness(secondaryWindowBrightness)
            return
        }

        releasePresentation()
        runCatching {
            val presentation = SecondaryScreenPresentation(
                outerContext = context,
                display = targetDisplay,
                lifecycleOwner = lifecycleOwner,
                viewModelStoreOwner = viewModelStoreOwner,
                savedStateRegistryOwner = savedStateRegistryOwner,
                allowFocus = secondaryFocusable,
                targetRefreshRate = targetRefreshRate,
                immersiveMode = immersiveMode,
                initialWindowBrightness = secondaryWindowBrightness,
                onForwardKeyEvent = onForwardKeyEvent,
                onForwardMotionEvent = onForwardMotionEvent,
                onSecondaryNonTextTouchUp = onSecondaryNonTextTouchUp,
                content = { DimmedSecondaryWrapper(secondaryContent) }
            )
            presentation.setOnDismissListener {
                if (!dismissingIntentionally &&
                    activePresentation === presentation
                ) {
                    activePresentation = null
                    if (isHostResumed && !keepOverlayDuringBackground && dualScreenPresentationAllowed && !manualSleepActive) {
                        scheduleRetryLadder()
                    }
                }
            }
            presentation.show()
            activePresentation = presentation
            if (isForegroundFallbackOverlay) {
                releaseOverlay()
            }
        }
    }

    private fun attachPersistentOverlay(renderPrimaryCompanionContent: Boolean) {
        val targetDisplay = findSecondaryDisplay() ?: return
        if (activeOverlayView != null &&
            activeOverlayDisplayId == targetDisplay.displayId &&
            isForegroundFallbackOverlay == renderPrimaryCompanionContent
        ) {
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
                    if (renderPrimaryCompanionContent) {
                        DimmedSecondaryWrapper(secondaryContent)
                    } else {
                        DimmedSecondaryWrapper(overlayContent)
                    }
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
                screenBrightness = secondaryWindowBrightness
            }

            windowManager.addView(composeView, params)
            activeOverlayWindowManager = windowManager
            activeOverlayParams = params
            activeOverlayLifecycleOwner = owner
            activeOverlayView = composeView
            activeOverlayDisplayId = targetDisplay.displayId
            isForegroundFallbackOverlay = renderPrimaryCompanionContent
            isOverlayMinimizedToPill = false
            onOverlayActiveChanged(!renderPrimaryCompanionContent)
        }.onFailure {
            releaseOverlay()
        }
    }

    companion object {
        private val DUAL_SCREEN_CONSOLES = setOf("nds", "3ds", "wiiu")
        private val RETRY_DELAYS_MS = longArrayOf(150L, 450L, 950L, 1_600L)

        fun isDualScreenConsole(consoleSlug: String): Boolean {
            return DUAL_SCREEN_CONSOLES.contains(consoleSlug.lowercase())
        }
    }
}
