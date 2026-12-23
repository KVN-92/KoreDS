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
 * - Unifies analog L2/R2 trigger axes (`AXIS_LTRIGGER`/`BRAKE`, `AXIS_RTRIGGER`/`GAS`) and digital
 *   `KEYCODE_BUTTON_L2`/`R2` events into a single composite hysteresis latch so Hall-effect and
 *   dual-signal gamepads fire strictly once per pull.
 * - Arbitrates digital `KEYCODE_DPAD_*`, `AXIS_HAT_X`/`Y`, and Left Stick (`AXIS_X`/`Y`) with
 *   active-hold ownership + cross-source release tail guard so simultaneous or synthesized signals
 *   never double-step.
 * - Drives a smart 3-stage repeat curve: `220ms` initial hold -> `95ms` medium -> `45ms` turbo.
 * - Routes Right Stick (`AXIS_Z`/`AXIS_RZ`) to smooth Companion scrolling & hysteresis-guarded paging.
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
        const val CROSS_SOURCE_DEDUP_TAIL_MS = 85L
        const val TRIGGER_PRESS_THRESHOLD = 0.55f
        const val TRIGGER_RELEASE_THRESHOLD = 0.20f
        const val TRIGGER_REFIRE_LOCKOUT_MS = 140L
        const val RIGHT_STICK_DEADZONE = 0.28f
        const val RIGHT_STICK_PAGE_ENGAGE = 0.45f
        const val RIGHT_STICK_PAGE_RELEASE = 0.22f
        const val RIGHT_STICK_INITIAL_HOLD_MS = 300L
        const val RIGHT_STICK_REPEAT_MS = 200L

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

    private var digitalHeldDirection: NavDirection? = null
    private var analogHeldDirection: NavDirection? = null
    private var lastDigitalReleaseMs: Long = -10_000L
    private var lastAnalogReleaseMs: Long = -10_000L

    private var l2AnalogPressed: Boolean = false
    private var l2DigitalPressed: Boolean = false
    private var l2Latched: Boolean = false
    private var lastL2FireMs: Long = -10_000L
    private var lastL2FireDigital: Boolean? = null

    private var r2AnalogPressed: Boolean = false
    private var r2DigitalPressed: Boolean = false
    private var r2Latched: Boolean = false
    private var lastR2FireMs: Long = -10_000L
    private var lastR2FireDigital: Boolean? = null

    private var rightStickScrollJob: Job? = null
    private var activeRightStickY: Float = 0f

    private var rightStickPageSign: Int = 0
    private var rightStickPageJob: Job? = null

    /**
     * Unifies digital `KEYCODE_BUTTON_L2` / `KEYCODE_BUTTON_R2` presses with analog trigger axes.
     * Returns true if this edge transition caused a fresh trigger action.
     */
    fun onDigitalTrigger(isLeft: Boolean, isDown: Boolean): Boolean {
        val now = clockMs()
        if (isLeft) {
            l2DigitalPressed = isDown
        } else {
            r2DigitalPressed = isDown
        }
        return evaluateCompositeTrigger(isLeft = isLeft, fromDigital = true, now = now)
    }

    fun onDigitalDpadDown(direction: NavDirection, smoothRampEnabled: Boolean) {
        val now = clockMs()
        if (digitalHeldDirection == direction && activeDirection == direction && repeatJob?.isActive == true) {
            return
        }
        digitalHeldDirection = direction

        // Absorb duplicate/synthesized DPAD DOWN when analog stick or HAT is already actively
        // holding this direction (or released within the 85ms cross-source bounce tail).
        if (analogHeldDirection == direction) {
            return
        }
        if (analogHeldDirection == null && (now - lastAnalogReleaseMs) <= CROSS_SOURCE_DEDUP_TAIL_MS) {
            return
        }

        startDirectionHold(direction, fromStick = false, smoothRampEnabled = smoothRampEnabled)
    }

    fun onDigitalDpadUp(direction: NavDirection) {
        val now = clockMs()
        if (digitalHeldDirection == direction) {
            digitalHeldDirection = null
            lastDigitalReleaseMs = now
        }
        if (activeDirection == direction && !activeDirectionFromStick) {
            if (analogHeldDirection == null) {
                stopDirectionHold()
            } else {
                activeDirectionFromStick = true
            }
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

        // 1. Composite Analog + Digital L2 / R2 hysteresis trigger latch
        if (!l2AnalogPressed && lTrigger >= TRIGGER_PRESS_THRESHOLD) {
            l2AnalogPressed = true
            handled = true
        } else if (l2AnalogPressed && lTrigger <= TRIGGER_RELEASE_THRESHOLD) {
            l2AnalogPressed = false
        }
        if (evaluateCompositeTrigger(isLeft = true, fromDigital = false, now = now)) {
            handled = true
        }

        if (!r2AnalogPressed && rTrigger >= TRIGGER_PRESS_THRESHOLD) {
            r2AnalogPressed = true
            handled = true
        } else if (r2AnalogPressed && rTrigger <= TRIGGER_RELEASE_THRESHOLD) {
            r2AnalogPressed = false
        }
        if (evaluateCompositeTrigger(isLeft = false, fromDigital = false, now = now)) {
            handled = true
        }

        // 2. HAT D-pad + Left Stick arbitrated against active digital DPAD hold
        val hatDir = resolveCardinalDirection(hatX, hatY, deadzone = 0.5f)
        val stickDir = resolveCardinalDirection(leftX, leftY, deadzone = deadzone)
        val rawAnalogDir = hatDir ?: stickDir

        val digitalOwnsHold = digitalHeldDirection != null ||
            (now - lastDigitalReleaseMs) <= CROSS_SOURCE_DEDUP_TAIL_MS

        if (rawAnalogDir != null) {
            handled = true
            analogHeldDirection = rawAnalogDir
            if (!digitalOwnsHold && activeDirection != rawAnalogDir) {
                startDirectionHold(
                    direction = rawAnalogDir,
                    fromStick = true,
                    smoothRampEnabled = smoothRampEnabled
                )
            }
        } else {
            if (analogHeldDirection != null) {
                analogHeldDirection = null
                lastAnalogReleaseMs = now
            }
            if (activeDirectionFromStick && activeDirection != null && digitalHeldDirection == null) {
                stopDirectionHold()
            }
        }

        // 3. Context-smart Right Stick with hysteresis-latched paging
        val ry = if (abs(rightY) >= RIGHT_STICK_DEADZONE) rightY else 0f

        if (isDualScreenCompanionVisible) {
            if (ry != 0f) {
                handled = true
                updateRightStickCompanionScroll(ry)
            } else {
                stopRightStickCompanionScroll()
            }
            if (isGameGridActive) {
                if (updateRightStickPaging(axisValue = rightX)) {
                    handled = true
                }
            } else {
                stopRightStickPaging()
            }
        } else {
            if (isGameGridActive) {
                stopRightStickCompanionScroll()
                if (updateRightStickPaging(axisValue = rightY)) {
                    handled = true
                }
            } else {
                stopRightStickPaging()
                if (ry != 0f) {
                    handled = true
                    updateRightStickCompanionScroll(ry)
                } else {
                    stopRightStickCompanionScroll()
                }
            }
        }

        return handled
    }

    fun resetDirectionalHolds() {
        stopDirectionHold()
        stopRightStickCompanionScroll()
        stopRightStickPaging()
        digitalHeldDirection = null
        analogHeldDirection = null
    }

    fun reset() {
        resetDirectionalHolds()
        l2AnalogPressed = false
        l2DigitalPressed = false
        l2Latched = false
        lastL2FireDigital = null
        r2AnalogPressed = false
        r2DigitalPressed = false
        r2Latched = false
        lastR2FireDigital = null
    }

    private fun evaluateCompositeTrigger(isLeft: Boolean, fromDigital: Boolean, now: Long): Boolean {
        return if (isLeft) {
            val combinedPressed = l2AnalogPressed || l2DigitalPressed
            if (combinedPressed && !l2Latched) {
                l2Latched = true
                val isCrossSourceBounce = lastL2FireDigital != null &&
                    lastL2FireDigital != fromDigital &&
                    (now - lastL2FireMs) < TRIGGER_REFIRE_LOCKOUT_MS
                if (!isCrossSourceBounce) {
                    lastL2FireMs = now
                    lastL2FireDigital = fromDigital
                    onTriggerL2()
                    true
                } else {
                    false
                }
            } else {
                if (!combinedPressed && l2Latched) {
                    l2Latched = false
                }
                false
            }
        } else {
            val combinedPressed = r2AnalogPressed || r2DigitalPressed
            if (combinedPressed && !r2Latched) {
                r2Latched = true
                val isCrossSourceBounce = lastR2FireDigital != null &&
                    lastR2FireDigital != fromDigital &&
                    (now - lastR2FireMs) < TRIGGER_REFIRE_LOCKOUT_MS
                if (!isCrossSourceBounce) {
                    lastR2FireMs = now
                    lastR2FireDigital = fromDigital
                    onTriggerR2()
                    true
                } else {
                    false
                }
            } else {
                if (!combinedPressed && r2Latched) {
                    r2Latched = false
                }
                false
            }
        }
    }

    private fun updateRightStickPaging(axisValue: Float): Boolean {
        val absVal = abs(axisValue)
        val desiredSign = when {
            rightStickPageSign == 0 && absVal >= RIGHT_STICK_PAGE_ENGAGE -> if (axisValue > 0f) 1 else -1
            rightStickPageSign != 0 && absVal <= RIGHT_STICK_PAGE_RELEASE -> 0
            rightStickPageSign != 0 && absVal >= RIGHT_STICK_PAGE_ENGAGE -> {
                val signNow = if (axisValue > 0f) 1 else -1
                if (signNow != rightStickPageSign) signNow else rightStickPageSign
            }
            else -> rightStickPageSign
        }

        if (desiredSign == 0) {
            stopRightStickPaging()
            return false
        }
        if (desiredSign != rightStickPageSign) {
            stopRightStickPaging()
            rightStickPageSign = desiredSign
            onRightStickPage(desiredSign)
            rightStickPageJob = scope.launch {
                delay(RIGHT_STICK_INITIAL_HOLD_MS)
                while (isActive && rightStickPageSign == desiredSign) {
                    onRightStickPage(desiredSign)
                    delay(RIGHT_STICK_REPEAT_MS)
                }
            }
        }
        return true
    }

    private fun stopRightStickPaging() {
        rightStickPageSign = 0
        rightStickPageJob?.cancel()
        rightStickPageJob = null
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
