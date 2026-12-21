package com.example.feature.shell

import android.view.KeyEvent
import com.example.core.plugins.KoreTab
import com.example.data.local.FaceButtonLayout
import com.example.system.ControllerKeyCatalog

/**
 * Pure, unit-testable routing decision for hardware controller key events on the primary deck.
 */
sealed class ControllerRouteDecision {
    data object Consumed : ControllerRouteDecision()
    data object SynthesizeConfirm : ControllerRouteDecision()
    data object PassThrough : ControllerRouteDecision()
}

/**
 * Encapsulates KoreDS hardware controller routing:
 * 1. Explicit Settings Pad Test capture (blocks navigation cleanly while recording DOWN/UP).
 * 2. L1/R1 top-level tab cycling when not typing into a text field.
 * 3. Nintendo vs. Xbox ABXY confirm/back mapping with a strict Root Back Guard so pressing B
 *    (or Back) never accidentally exits or closes KoreDS, and Nintendo B ACTION_UP never leaks.
 * 4. Context-aware L2/R2 (Emulator Manager filters, Game Grid A-Z Jump, Settings 5 category tabs),
 *    X (Game Grid Quick Action Sheet / Emulator Manager Reset Auto),
 *    Y (Game Grid Instant Favorite / Emulator Manager Secondary Y),
 *    Select/View (Global Search / Voice), and Start/Menu (Quick Actions / Top Bar).
 * 5. Optional index-locked grid navigation (DPAD + Confirm) routed to the active 3-stage grid controller.
 */
object ControllerInputRouter {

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
        onGridDpadDown: (NavDirection) -> Unit = {},
        onGridDpadUp: (NavDirection) -> Unit = {},
        onGridConfirm: () -> Unit = {},
        onTriggerL2: () -> Unit = {},
        onTriggerR2: () -> Unit = {},
        onButtonX: () -> Unit = {},
        onButtonY: () -> Unit = {},
        onButtonStart: () -> Unit = {},
        onButtonSelect: () -> Unit = {}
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

        val isMappedBackKey = keyCode == KeyEvent.KEYCODE_BACK ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_B && buttonLayout == FaceButtonLayout.XBOX) ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_A && buttonLayout == FaceButtonLayout.NINTENDO)

        val isMappedConfirmKey = keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_A && buttonLayout == FaceButtonLayout.XBOX) ||
            (keyCode == KeyEvent.KEYCODE_BUTTON_B && buttonLayout == FaceButtonLayout.NINTENDO)

        // 2. Always consume UP events for mapped back/confirm keys and locked grid DPAD keys so Android never leaks them
        if (!isTextEditing && action == KeyEvent.ACTION_UP) {
            if (isMappedBackKey) return ControllerRouteDecision.Consumed
            if (keyCode == KeyEvent.KEYCODE_BUTTON_B && buttonLayout == FaceButtonLayout.NINTENDO) {
                return ControllerRouteDecision.Consumed
            }
            if (isGridNavLocked) {
                val dpadDir = keyCodeToNavDirection(keyCode)
                if (dpadDir != null) {
                    onGridDpadUp(dpadDir)
                    return ControllerRouteDecision.Consumed
                }
                if (isMappedConfirmKey) {
                    return ControllerRouteDecision.Consumed
                }
            }
        }

        // 3. Index-locked Console / Game Grid DPAD interception (feeds custom 3-stage repeat engine)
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
                    onCycleTab(-1)
                    return ControllerRouteDecision.Consumed
                }
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    onCycleTab(1)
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
                        ControllerRouteDecision.SynthesizeConfirm
                    }
                }
                KeyEvent.KEYCODE_BUTTON_A -> {
                    if (buttonLayout == FaceButtonLayout.NINTENDO) {
                        onBackAction()
                        return ControllerRouteDecision.Consumed
                    }
                }
                KeyEvent.KEYCODE_BUTTON_L2 -> {
                    if (isEmulatorManagerOpen || isGameGridOpen || isSettingsTabOpen) {
                        onTriggerL2()
                        return ControllerRouteDecision.Consumed
                    }
                }
                KeyEvent.KEYCODE_BUTTON_R2 -> {
                    if (isEmulatorManagerOpen || isGameGridOpen || isSettingsTabOpen) {
                        onTriggerR2()
                        return ControllerRouteDecision.Consumed
                    }
                }
                KeyEvent.KEYCODE_BUTTON_X -> {
                    if (isEmulatorManagerOpen || isGameGridOpen) {
                        onButtonX()
                        return ControllerRouteDecision.Consumed
                    }
                }
                KeyEvent.KEYCODE_BUTTON_Y -> {
                    if (isEmulatorManagerOpen || isGameGridOpen) {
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
                    onButtonSelect()
                    return ControllerRouteDecision.Consumed
                }
            }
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
