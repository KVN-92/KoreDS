package com.example.ui.dualscreen

import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * Renders KoreDS's dedicated Lower Deck UI on the AYN Thor's 3.92" secondary AMOLED screen
 * via Android's DisplayManager Presentation API, and cleanly releases the window whenever
 * a DS/3DS emulator launches.
 */
class SecondaryScreenPresentation(
    outerContext: Context,
    display: Display,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
    private val content: @Composable () -> Unit
) : Presentation(outerContext, display) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Do not steal gamepad/D-pad window focus away from the primary 6.0" top display
        window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)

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
}

class DualScreenController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val viewModelStoreOwner: ViewModelStoreOwner,
    private val savedStateRegistryOwner: SavedStateRegistryOwner,
    private val onSecondaryConnectionChanged: (Boolean) -> Unit,
    private val secondaryContent: @Composable () -> Unit
) {
    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private var activePresentation: SecondaryScreenPresentation? = null
    private var listenerRegistered = false

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = syncPresentation()
        override fun onDisplayRemoved(displayId: Int) = syncPresentation()
        override fun onDisplayChanged(displayId: Int) {
            if (activePresentation?.display?.displayId == displayId &&
                activePresentation?.display?.isValid == false
            ) {
                releasePresentation()
                syncPresentation()
            }
        }
    }

    fun start() {
        if (!listenerRegistered) {
            displayManager.registerDisplayListener(displayListener, null)
            listenerRegistered = true
        }
        syncPresentation()
    }

    fun releasePresentation() {
        runCatching {
            activePresentation?.dismiss()
        }
        activePresentation = null
    }

    fun stop() {
        if (listenerRegistered) {
            runCatching { displayManager.unregisterDisplayListener(displayListener) }
            listenerRegistered = false
        }
        releasePresentation()
    }

    fun syncPresentation() {
        val presentationDisplays =
            displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
                .filter { it.displayId != Display.DEFAULT_DISPLAY && it.isValid }

        val targetDisplay = presentationDisplays.firstOrNull()
        onSecondaryConnectionChanged(targetDisplay != null)

        if (targetDisplay == null) {
            releasePresentation()
            return
        }

        if (activePresentation?.display?.displayId == targetDisplay.displayId &&
            activePresentation?.isShowing == true
        ) {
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
                content = secondaryContent
            ).also { it.show() }
        }
    }
}
