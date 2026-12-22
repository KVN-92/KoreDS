package com.example.feature.shell

import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import com.example.core.plugins.KoreTab
import com.example.data.local.FaceButtonLayout
import com.example.system.ControllerKeyCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure, unit-testable routing decision for hardware controller key events on the primary deck.
 */
sealed class ControllerRouteDecision {
    data object Consumed : ControllerRouteDecision()
    data object SynthesizeConfirm : ControllerRouteDecision()
    data object PassThrough : ControllerRouteDecision()
}

/**
 * Semantic controller buttons participating in the universal 400ms Tap vs. Hold state machine.
 */
enum class TapHoldButton {
    SEMANTIC_Y,
    SEMANTIC_X,
    START
}

/**
 * Coroutine-driven 400ms Tap vs. Hold state machine for Y, X, and START:
 * - Holding a button for [holdThresholdMs] fires [onHold] immediately and suppresses [onTap] on release.
 * - Releasing before [holdThresholdMs] cancels the hold timer and fires [onTap] cleanly.
 * - Calling [cancelAll] cancels pending timers on focus loss, pause, text editing, or Pad Test capture.
 */
class ControllerTapHoldTracker(
    private val scope: CoroutineScope,
    private val holdThresholdMs: Long = DEFAULT_HOLD_THRESHOLD_MS,
    private val onTap: (TapHoldButton) -> Unit,
    private val onHold: (TapHoldButton) -> Unit
) {
    private val activeJobs = mutableMapOf<TapHoldButton, Job>()
    private val holdFired = mutableSetOf<TapHoldButton>()
    private val pressedButtons = mutableSetOf<TapHoldButton>()

    fun onButtonDown(button: TapHoldButton) {
        if (button in pressedButtons) return
        pressedButtons.add(button)
        holdFired.remove(button)
        activeJobs.remove(button)?.cancel()
        activeJobs[button] = scope.launch {
            delay(holdThresholdMs)
            if (button in pressedButtons) {
                holdFired.add(button)
                onHold(button)
            }
        }
    }

    fun onButtonUp(button: TapHoldButton) {
        activeJobs.remove(button)?.cancel()
        val wasDown = pressedButtons.remove(button)
        val didFireHold = holdFired.remove(button)
        if (wasDown && !didFireHold) {
            onTap(button)
        }
    }

    fun cancelAll() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        holdFired.clear()
        pressedButtons.clear()
    }

    companion object {
        const val DEFAULT_HOLD_THRESHOLD_MS: Long = 400L
    }
}

/**
 * Encapsulates KoreDS hardware controller routing:
 * 1. Normalizes physical face-button locations via Android 13+ `InputDevice.getKeyCodeForKeyLocation`
 *    (plus optional firmware A/B swap) so `FaceButtonLayout.NINTENDO` guarantees physical East = Confirm
 *    and physical South = Back across standard Xbox HID and Switch `.kl` controllers alike.
 * 2. Explicit Settings Pad Test capture (blocks navigation cleanly while recording DOWN/UP).
 * 3. L1/R1 top-level tab cycling when not typing into a text field or inside the Quick Settings Blade.
 * 4. Nintendo vs. Xbox ABXY confirm/back mapping with a strict Root Back Guard so pressing Back/South
 *    never accidentally exits or closes KoreDS, and mapped UP events never leak.
 * 5. Unified L2/R2 digital trigger forwarding (`onTriggerKey`) so dual-signal Hall triggers never double-fire.
 * 6. Index-locked navigation (DPAD + Confirm) for Grids, Settings rows, and Quick Settings Blade.
 * 7. Full DOWN/UP interception for X, Y, and START to power universal 400ms Tap vs. Hold shortcuts.
 */
object ControllerInputRouter {

    /**
     * Resolves a raw gamepad face keyCode into canonical positional Android HID keyCodes:
     * - Physical South -> `KEYCODE_BUTTON_A`
     * - Physical East  -> `KEYCODE_BUTTON_B`
     * - Physical West  -> `KEYCODE_BUTTON_X`
     * - Physical North -> `KEYCODE_BUTTON_Y`
     */
    fun resolvePositionalKeyCode(
        keyCode: Int,
        device: InputDevice?,
        swapPhysicalAbSignals: Boolean = false
    ): Int {
        var positional = keyCode
        val isFaceButton = keyCode == KeyEvent.KEYCODE_BUTTON_A ||
            keyCode == KeyEvent.KEYCODE_BUTTON_B ||
            keyCode == KeyEvent.KEYCODE_BUTTON_X ||
            keyCode == KeyEvent.KEYCODE_BUTTON_Y

        if (isFaceButton && device != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val codeAtSouth = device.getKeyCodeForKeyLocation(KeyEvent.KEYCODE_BUTTON_A)
                val codeAtEast = device.getKeyCodeForKeyLocation(KeyEvent.KEYCODE_BUTTON_B)
                val codeAtWest = device.getKeyCodeForKeyLocation(KeyEvent.KEYCODE_BUTTON_X)
                val codeAtNorth = device.getKeyCodeForKeyLocation(KeyEvent.KEYCODE_BUTTON_Y)

                if (codeAtSouth != KeyEvent.KEYCODE_UNKNOWN &&
                    codeAtEast != KeyEvent.KEYCODE_UNKNOWN &&
                    codeAtSouth != codeAtEast
                ) {
                    positional = when (keyCode) {
                        codeAtSouth -> KeyEvent.KEYCODE_BUTTON_A
                        codeAtEast -> KeyEvent.KEYCODE_BUTTON_B
                        codeAtWest -> if (codeAtWest != codeAtNorth) KeyEvent.KEYCODE_BUTTON_X else keyCode
                        codeAtNorth -> if (codeAtWest != codeAtNorth) KeyEvent.KEYCODE_BUTTON_Y else keyCode
                        else -> keyCode
                    }
                }
            }
        }

        if (swapPhysicalAbSignals && isFaceButton) {
            positional = when (positional) {
                KeyEvent.KEYCODE_BUTTON_A -> KeyEvent.KEYCODE_BUTTON_B
                KeyEvent.KEYCODE_BUTTON_B -> KeyEvent.KEYCODE_BUTTON_A
                else -> positional
            }
        }
        return positional
    }

    fun routeKeyEvent(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        currentTab: KoreTab,
        isPadTestCapturing: Boolean,
        isTextEditing: Boolean,
        buttonLayout: FaceButtonLayout,
        onPadTestKey: (keyCode: Int, isDown: Boolean) -> Unit,
        onCycleTab: (delta: Int) -> Unit,
        onBackAction: () -> Boolean,
        isEmulatorManagerOpen: Boolean = false,
        isGameGridOpen: Boolean = false,
        isSettingsTabOpen: Boolean = (currentTab == KoreTab.SETTINGS && !isEmulatorManagerOpen),
        isGridNavLocked: Boolean = false,
        isQuickBladeOpen: Boolean = false,
        onGridDpadDown: (NavDirection) -> Unit = {},
        onGridDpadUp: (NavDirection) -> Unit = {},
        onGridConfirm: () -> Unit = {},
        onTriggerL2: () -> Unit = {},
        onTriggerR2: () -> Unit = {},
        onTriggerKey: ((isLeft: Boolean, isDown: Boolean) -> Unit)? = null,
        onButtonX: () -> Unit = {},
        onButtonXUp: (() -> Unit)? = null,
        onButtonY: () -> Unit = {},
        onButtonYUp: (() -> Unit)? = null,
        onButtonStart: () -> Unit = {},
        onButtonStartUp: (() -> Unit)? = null,
        onButtonSelect: () -> Unit = {},
        isPageActionShortcutsEnabled: Boolean = false,
        onHomeKey: (() -> Boolean)? = null
    ): ControllerRouteDecision {
        // 1. Explicit "Start Pad Test" capture mode on Settings Companion
        if (currentTab == KoreTab.SETTINGS &&
            isPadTestCapturing &&
            ControllerKeyCatalog.isTestableGamepadKey(keyCode)
        ) {
            if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                onPadTestKey(keyCode, true)
            } else if (action == KeyEvent.ACTION_UP) {
                onPadTestKey(keyCode, false)
            }
            return ControllerRouteDecision.Consumed
        }

        if (keyCode == KeyEvent.KEYCODE_HOME && onHomeKey != null) {
            if (action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
                if (onHomeKey()) {
                    return ControllerRouteDecision.Consumed
                }
            } else if (action == KeyEvent.ACTION_UP) {
                return ControllerRouteDecision.Consumed
            }
        }

        val isMappedBackKey = keyCode == KeyEvent.KEYCODE_BACK ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_B && buttonLayout == FaceButtonLayout.XBOX) ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_A && buttonLayout == FaceButtonLayout.NINTENDO)

        val isMappedConfirmKey = keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_A && buttonLayout == FaceButtonLayout.XBOX) ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_B && buttonLayout == FaceButtonLayout.NINTENDO)

        val isStartKey = keyCode == KeyEvent.KEYCODE_BUTTON_START || keyCode == KeyEvent.KEYCODE_MENU
        val shortcutsActive = !isQuickBladeOpen &&
            (isEmulatorManagerOpen || isGameGridOpen || isPageActionShortcutsEnabled || isSettingsTabOpen)

        // L2 / R2 triggers are active only in Game Grids and Emulator Manager (disabled in Settings & Quick Blade)
        val isTriggerContextActive = !isQuickBladeOpen && (isEmulatorManagerOpen || isGameGridOpen)

        // 2. Always consume UP events for mapped back/confirm, Tap-vs-Hold shortcuts, trigger latches, and locked DPAD keys
        if (!isTextEditing && action == KeyEvent.ACTION_UP) {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_L2 || keyCode == KeyEvent.KEYCODE_BUTTON_R2) {
                if (isTriggerContextActive && onTriggerKey != null) {
                    onTriggerKey(keyCode == KeyEvent.KEYCODE_BUTTON_L2, false)
                    return ControllerRouteDecision.Consumed
                } else if (isTriggerContextActive) {
                    return ControllerRouteDecision.Consumed
                }
            }
            if (isStartKey && onButtonStartUp != null) {
                onButtonStartUp()
                return ControllerRouteDecision.Consumed
            }
            if (keyCode == KeyEvent.KEYCODE_BUTTON_X && onButtonXUp != null) {
                onButtonXUp()
                return ControllerRouteDecision.Consumed
            }
            if (keyCode == KeyEvent.KEYCODE_BUTTON_Y && onButtonYUp != null) {
                onButtonYUp()
                return ControllerRouteDecision.Consumed
            }
            if (isMappedBackKey || isMappedConfirmKey) {
                return ControllerRouteDecision.Consumed
            }
            if (isGridNavLocked) {
                val dpadDir = keyCodeToNavDirection(keyCode)
                if (dpadDir != null) {
                    onGridDpadUp(dpadDir)
                    return ControllerRouteDecision.Consumed
                }
            }
        }

        // 3. Unified L2 / R2 digital trigger DOWN handling (absorbs repeats & feeds composite latch)
        if (!isTextEditing && action == KeyEvent.ACTION_DOWN &&
            (keyCode == KeyEvent.KEYCODE_BUTTON_L2 || keyCode == KeyEvent.KEYCODE_BUTTON_R2) &&
            isTriggerContextActive
        ) {
            if (repeatCount == 0) {
                val isLeft = keyCode == KeyEvent.KEYCODE_BUTTON_L2
                if (onTriggerKey != null) {
                    onTriggerKey(isLeft, true)
                } else if (isLeft) {
                    onTriggerL2()
                } else {
                    onTriggerR2()
                }
            }
            return ControllerRouteDecision.Consumed
        }

        // 4. Index-locked Console / Game Grid / Settings Row / Quick Blade DPAD & Confirm interception
        if (!isTextEditing && isGridNavLocked && action == KeyEvent.ACTION_DOWN) {
            val dpadDir = keyCodeToNavDirection(keyCode)
            if (dpadDir != null) {
                if (repeatCount == 0) {
                    onGridDpadDown(dpadDir)
                }
                return ControllerRouteDecision.Consumed
            }
            if (isMappedConfirmKey) {
                if (repeatCount == 0) {
                    onGridConfirm()
                }
                return ControllerRouteDecision.Consumed
            }
        }

        if (!isTextEditing && action == KeyEvent.ACTION_DOWN && repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    if (!isQuickBladeOpen) onCycleTab(-1)
                    return ControllerRouteDecision.Consumed
                }
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    if (!isQuickBladeOpen) onCycleTab(1)
                    return ControllerRouteDecision.Consumed
                }
                KeyEvent.KEYCODE_BACK -> {
                    onBackAction()
                    // Root Back Guard: never allow Back to exit/close the KoreDS Home launcher
                    return ControllerRouteDecision.Consumed
                }
                KeyEvent.KEYCODE_BUTTON_B -> {
                    return if (buttonLayout == FaceButtonLayout.XBOX) {
                        onBackAction()
                        ControllerRouteDecision.Consumed
                    } else {
                        // Nintendo layout: physical East = Confirm
                        ControllerRouteDecision.SynthesizeConfirm
                    }
                }
                KeyEvent.KEYCODE_BUTTON_A -> {
                    return if (buttonLayout == FaceButtonLayout.NINTENDO) {
                        // Nintendo layout: physical South = Back
                        onBackAction()
                        ControllerRouteDecision.Consumed
                    } else {
                        // Xbox layout: physical South = Confirm
                        ControllerRouteDecision.SynthesizeConfirm
                    }
                }
                KeyEvent.KEYCODE_BUTTON_X -> {
                    if (shortcutsActive) {
                        onButtonX()
                        return ControllerRouteDecision.Consumed
                    }
                }
                KeyEvent.KEYCODE_BUTTON_Y -> {
                    if (shortcutsActive) {
                        onButtonY()
                        return ControllerRouteDecision.Consumed
                    }
                }
                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> {
                    onButtonStart()
                    return ControllerRouteDecision.Consumed
                }
                KeyEvent.KEYCODE_BUTTON_SELECT -> {
                    if (!isQuickBladeOpen) {
                        onButtonSelect()
                    }
                    return ControllerRouteDecision.Consumed
                }
            }
        }

        // Prevent held A/B/X/Y/START repeats from leaking into Android's default handlers
        if (!isTextEditing && action == KeyEvent.ACTION_DOWN && repeatCount > 0 &&
            (isMappedBackKey || isMappedConfirmKey || isStartKey ||
                keyCode == KeyEvent.KEYCODE_BUTTON_X || keyCode == KeyEvent.KEYCODE_BUTTON_Y)
        ) {
            return ControllerRouteDecision.Consumed
        }

        return ControllerRouteDecision.PassThrough
    }

    fun keyCodeToNavDirection(keyCode: Int): NavDirection? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> NavDirection.UP
        KeyEvent.KEYCODE_DPAD_DOWN -> NavDirection.DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> NavDirection.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> NavDirection.RIGHT
        else -> null
    }
}
