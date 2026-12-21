package com.example.feature.shell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class NavDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

enum class GridNavEvent {
    MOVE_UP,
    MOVE_DOWN,
    MOVE_LEFT,
    MOVE_RIGHT,
    PAGE_UP,
    PAGE_DOWN,
    CONFIRM
}

/**
 * Pure, unit-testable state machine for console-grade hardware controller axes & repeat timing:
 * - Deduplicates `AXIS_HAT_X`/`Y` against digital `KEYCODE_DPAD_*` within a 35ms window
 * - Applies configurable left-stick deadzone (`0.10f..0.45f`) with crisp cardinal dominance
 * - Detects analog L2/R2 triggers (`AXIS_LTRIGGER`/`BRAKE`, `AXIS_RTRIGGER`/`GAS`) using hysteresis
 *   (press >= 0.55f, release <= 0.25f) so Xbox/AYN/Bluetooth triggers work identically to digital keys
 * - Drives a smart 3-stage repeat curve: `220ms` initial hold -> `95ms` medium -> `45ms` turbo
 * - Routes Right Stick (`AXIS_Z`/`AXIS_RZ`) to smooth Companion scrolling & fast grid paging
 */
class ControllerMotionEngine(
    private val scope: CoroutineScope,
    private val onDirectionalStep: (NavDirection) -> Unit,
    private val onTriggerL2: () -> Unit,
    private val onTriggerR2: () -> Unit,
    private val onRightStickCompanionScroll: (Float) -> Unit,
    private val onRightStickPage: (deltaPages: Int) -> Unit,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val INITIAL_HOLD_DELAY_MS = 220L
        const val STAGE1_REPEAT_MS = 95L
        const val STAGE1_STEPS = 5
        const val STAGE2_TURBO_MS = 45L
        const val HAT_DPAD_DEDUP_WINDOW_MS = 35L
        const val TRIGGER_PRESS_THRESHOLD = 0.55f
        const val TRIGGER_RELEASE_THRESHOLD = 0.25f
        const val RIGHT_STICK_DEADZONE = 0.28f
        const val RIGHT_STICK_PAGE_COOLDOWN_MS = 210L

        /** Pure helper computing the next delay in ms for step index [repeatIndex] (0 = initial hold). */
        fun delayForRepeatStep(repeatIndex: Int, smoothRampEnabled: Boolean): Long {
            if (!smoothRampEnabled) {
                return if (repeatIndex == 0) 260L else 105L
            }
            return when {
                repeatIndex <= 0 -> INITIAL_HOLD_DELAY_MS
                repeatIndex <= STAGE1_STEPS -> STAGE1_REPEAT_MS
                else -> STAGE2_TURBO_MS
            }
        }

        /** Resolves dominant cardinal direction from normalized analog X/Y with configurable deadzone. */
        fun resolveCardinalDirection(axisX: Float, axisY: Float, deadzone: Float): NavDirection? {
            val dz = deadzone.coerceIn(0.10f, 0.45f)
            val ax = abs(axisX)
            val ay = abs(axisY)
            if (ax < dz && ay < dz) return null
            return if (ax >= ay) {
                if (axisX < 0f) NavDirection.LEFT else NavDirection.RIGHT
            } else {
                if (axisY < 0f) NavDirection.UP else NavDirection.DOWN
            }
        }
    }

    private var activeDirection: NavDirection? = null
    private var activeDirectionFromStick: Boolean = false
    private var repeatJob: Job? = null
    private var lastDigitalDpadMs: Long = 0L

    private var l2Engaged: Boolean = false
    private var r2Engaged: Boolean = false

    private var rightStickScrollJob: Job? = null
    private var activeRightStickY: Float = 0f
    private var lastRightStickPageMs: Long = 0L

    fun onDigitalDpadDown(direction: NavDirection, smoothRampEnabled: Boolean) {
        lastDigitalDpadMs = clockMs()
        if (activeDirection == direction && !activeDirectionFromStick && repeatJob?.isActive == true) {
            return
        }
        startDirectionHold(direction, fromStick = false, smoothRampEnabled = smoothRampEnabled)
    }

    fun onDigitalDpadUp(direction: NavDirection) {
        lastDigitalDpadMs = clockMs()
        if (activeDirection == direction && !activeDirectionFromStick) {
            stopDirectionHold()
        }
    }

    /**
     * Processes hardware gamepad axes from `MotionEvent`.
     * Returns true if any axis actively changed or triggered navigation/scroll state.
     */
    fun onAxesChanged(
        leftX: Float,
        leftY: Float,
        hatX: Float,
        hatY: Float,
        lTrigger: Float,
        rTrigger: Float,
        rightX: Float,
        rightY: Float,
        deadzone: Float,
        smoothRampEnabled: Boolean,
        isDualScreenCompanionVisible: Boolean,
        isGameGridActive: Boolean
    ): Boolean {
        var handled = false
        val now = clockMs()

        // 1. Analog L2 / R2 hysteresis trigger edge detection
        if (!l2Engaged && lTrigger >= TRIGGER_PRESS_THRESHOLD) {
            l2Engaged = true
            onTriggerL2()
            handled = true
        } else if (l2Engaged && lTrigger <= TRIGGER_RELEASE_THRESHOLD) {
            l2Engaged = false
        }

        if (!r2Engaged && rTrigger >= TRIGGER_PRESS_THRESHOLD) {
            r2Engaged = true
            onTriggerR2()
            handled = true
        } else if (r2Engaged && rTrigger <= TRIGGER_RELEASE_THRESHOLD) {
            r2Engaged = false
        }

        // 2. HAT D-pad (deduplicated against digital DPAD keys within 35ms) + Left Stick
        val hatDir = resolveCardinalDirection(hatX, hatY, deadzone = 0.5f)
        val stickDir = resolveCardinalDirection(leftX, leftY, deadzone = deadzone)

        val effectiveDir = when {
            hatDir != null && (now - lastDigitalDpadMs) > HAT_DPAD_DEDUP_WINDOW_MS -> hatDir
            stickDir != null -> stickDir
            else -> null
        }

        if (effectiveDir != null) {
            handled = true
            if (activeDirection != effectiveDir) {
                startDirectionHold(
                    direction = effectiveDir,
                    fromStick = true,
                    smoothRampEnabled = smoothRampEnabled
                )
            }
        } else if (activeDirectionFromStick && activeDirection != null) {
            stopDirectionHold()
        }

        // 3. Context-smart Right Stick:
        //    - Dual-Screen mode: Right Stick Up/Down smoothly scrolls Companion / RA list;
        //      Right Stick Left/Right fast-pages the game grid.
        //    - Single-Screen mode: Right Stick Up/Down fast-pages the game grid (or scrolls RA list).
        val rx = if (abs(rightX) >= RIGHT_STICK_DEADZONE) rightX else 0f
        val ry = if (abs(rightY) >= RIGHT_STICK_DEADZONE) rightY else 0f

        if (isDualScreenCompanionVisible) {
            if (ry != 0f) {
                handled = true
                updateRightStickCompanionScroll(ry)
            } else {
                stopRightStickCompanionScroll()
            }
            if (isGameGridActive && rx != 0f && (now - lastRightStickPageMs) >= RIGHT_STICK_PAGE_COOLDOWN_MS) {
                lastRightStickPageMs = now
                onRightStickPage(if (rx > 0f) 1 else -1)
                handled = true
            }
        } else {
            if (isGameGridActive) {
                stopRightStickCompanionScroll()
                if (ry != 0f && (now - lastRightStickPageMs) >= RIGHT_STICK_PAGE_COOLDOWN_MS) {
                    lastRightStickPageMs = now
                    onRightStickPage(if (ry > 0f) 1 else -1)
                    handled = true
                }
            } else if (ry != 0f) {
                handled = true
                updateRightStickCompanionScroll(ry)
            } else {
                stopRightStickCompanionScroll()
            }
        }

        return handled
    }

    fun reset() {
        stopDirectionHold()
        stopRightStickCompanionScroll()
        l2Engaged = false
        r2Engaged = false
    }

    private fun startDirectionHold(
        direction: NavDirection,
        fromStick: Boolean,
        smoothRampEnabled: Boolean
    ) {
        stopDirectionHold()
        activeDirection = direction
        activeDirectionFromStick = fromStick
        onDirectionalStep(direction)
        repeatJob = scope.launch {
            var stepIndex = 0
            while (isActive && activeDirection == direction) {
                delay(delayForRepeatStep(stepIndex, smoothRampEnabled))
                if (isActive && activeDirection == direction) {
                    onDirectionalStep(direction)
                    stepIndex++
                }
            }
        }
    }

    private fun stopDirectionHold() {
        repeatJob?.cancel()
        repeatJob = null
        activeDirection = null
        activeDirectionFromStick = false
    }

    private fun updateRightStickCompanionScroll(yDeflection: Float) {
        activeRightStickY = yDeflection
        if (rightStickScrollJob?.isActive == true) return
        rightStickScrollJob = scope.launch {
            while (isActive && abs(activeRightStickY) >= RIGHT_STICK_DEADZONE) {
                onRightStickCompanionScroll(activeRightStickY * 34f)
                delay(16L)
            }
        }
    }

    private fun stopRightStickCompanionScroll() {
        activeRightStickY = 0f
        rightStickScrollJob?.cancel()
        rightStickScrollJob = null
    }
}
