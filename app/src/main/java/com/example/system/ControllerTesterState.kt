package com.example.system

import android.view.KeyEvent
import com.example.data.local.FaceButtonLayout

data class ControllerTesterState(
    val isCapturing: Boolean = false,
    val pressedKeyCodes: Set<Int> = emptySet(),
    val lastButtonLabel: String? = null,
    val totalPressCount: Int = 0,
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f
)

object ControllerKeyCatalog {
    val testableKeyCodes: Set<Int> = setOf(
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y,
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_L2,
        KeyEvent.KEYCODE_BUTTON_R2,
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_BUTTON_SELECT,
        KeyEvent.KEYCODE_BUTTON_THUMBL,
        KeyEvent.KEYCODE_BUTTON_THUMBR
    )

    fun isTestableGamepadKey(keyCode: Int): Boolean = keyCode in testableKeyCodes

    fun labelForKey(keyCode: Int, layout: FaceButtonLayout): String = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> "D-Pad Up"
        KeyEvent.KEYCODE_DPAD_DOWN -> "D-Pad Down"
        KeyEvent.KEYCODE_DPAD_LEFT -> "D-Pad Left"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "D-Pad Right"
        KeyEvent.KEYCODE_DPAD_CENTER -> "D-Pad Center"
        KeyEvent.KEYCODE_BUTTON_A -> if (layout == FaceButtonLayout.NINTENDO) "B (Bottom • Back)" else "A (Bottom • Confirm)"
        KeyEvent.KEYCODE_BUTTON_B -> if (layout == FaceButtonLayout.NINTENDO) "A (Right • Confirm)" else "B (Right • Back)"
        KeyEvent.KEYCODE_BUTTON_X -> if (layout == FaceButtonLayout.NINTENDO) "Y (Left)" else "X (Left)"
        KeyEvent.KEYCODE_BUTTON_Y -> if (layout == FaceButtonLayout.NINTENDO) "X (Top)" else "Y (Top)"
        KeyEvent.KEYCODE_BUTTON_L1 -> "L1 Shoulder"
        KeyEvent.KEYCODE_BUTTON_R1 -> "R1 Shoulder"
        KeyEvent.KEYCODE_BUTTON_L2 -> "L2 Trigger"
        KeyEvent.KEYCODE_BUTTON_R2 -> "R2 Trigger"
        KeyEvent.KEYCODE_BUTTON_START -> "Start"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
        KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3 Stick Click"
        KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3 Stick Click"
        else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
    }
}
