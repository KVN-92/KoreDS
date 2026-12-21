package com.example.util

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Cached, rate-limited multi-tier haptic feedback engine for 120Hz handheld controller feel:
 * - Resolves the system [Vibrator] once instead of calling `getSystemService` on every D-pad step
 * - Rate-limits light focus ticks (>= 45ms) so rapid hold-scrolling never queues blocking IPC calls
 * - Differentiates tactile signatures: Focus Tick, Confirm Click, Favorite Double-Pulse, Boundary Thud
 */
object HapticHelper {

    private const val MIN_FOCUS_TICK_INTERVAL_MS = 45L
    private const val MIN_BOUNDARY_THUD_INTERVAL_MS = 120L

    @Volatile
    private var cachedVibrator: Vibrator? = null

    @Volatile
    private var vibratorResolved: Boolean = false

    @Volatile
    private var lastFocusTickMs: Long = 0L

    @Volatile
    private var lastBoundaryThudMs: Long = 0L

    private fun resolveVibrator(context: Context): Vibrator? {
        if (vibratorResolved) return cachedVibrator
        synchronized(this) {
            if (!vibratorResolved) {
                val appCtx = context.applicationContext ?: context
                cachedVibrator = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                        vm?.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    }
                }.getOrNull()
                vibratorResolved = true
            }
        }
        return cachedVibrator
    }

    fun performFocusTick(context: Context, enabled: Boolean) {
        if (!enabled) return
        val now = runCatching { SystemClock.uptimeMillis() }.getOrDefault(System.currentTimeMillis())
        if (now - lastFocusTickMs < MIN_FOCUS_TICK_INTERVAL_MS) return
        lastFocusTickMs = now

        vibrateSafe(context) { vibrator ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(8L, 45))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(8L)
            }
        }
    }

    fun performConfirmClick(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibrateSafe(context) { vibrator ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(14L, 120))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(14L)
            }
        }
    }

    fun performFavoritePulse(context: Context, enabled: Boolean) {
        if (!enabled) return
        vibrateSafe(context) { vibrator ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 12L, 38L, 16L),
                        intArrayOf(0, 90, 0, 140),
                        -1
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 12L, 38L, 16L), -1)
            }
        }
    }

    fun performBoundaryThud(context: Context, enabled: Boolean) {
        if (!enabled) return
        val now = runCatching { SystemClock.uptimeMillis() }.getOrDefault(System.currentTimeMillis())
        if (now - lastBoundaryThudMs < MIN_BOUNDARY_THUD_INTERVAL_MS) return
        lastBoundaryThudMs = now

        vibrateSafe(context) { vibrator ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(18L, 95))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
        }
    }

    private inline fun vibrateSafe(context: Context, block: (Vibrator) -> Unit) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (vibrator.hasVibrator()) {
                block(vibrator)
            }
        }
    }
}
