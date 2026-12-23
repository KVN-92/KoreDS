package com.example.ui.dualscreen

/**
 * Coordinates lifecycle state and anti-loop cooldown guards between `MainActivity` (Display 0)
 * and `SecondaryHomeActivity` (Display 1) so pressing the hardware Home button reliably restores
 * both screens without launching bring-to-front loops.
 */
object DualScreenSessionBridge {
    const val SECONDARY_HOME_LAUNCH_COOLDOWN_MS = 1_500L
    const val MAIN_BRING_TO_FRONT_COOLDOWN_MS = 1_200L

    @Volatile
    var isMainActivityResumed: Boolean = false

    @Volatile
    var isSecondaryHomeResumed: Boolean = false

    @Volatile
    var suppressSecondaryHomeAutoLaunch: Boolean = false

    @Volatile
    var lastSecondaryHomeLaunchAtMs: Long = 0L

    @Volatile
    var lastMainBringToFrontAtMs: Long = 0L

    @Volatile
    var onSecondaryHomeWoke: (() -> Unit)? = null

    @Volatile
    var onSendSecondaryHomeToBack: (() -> Unit)? = null

    @Volatile
    var onApplySecondaryWindowBrightness: ((windowBrightness: Float, oledDimAlpha: Float) -> Unit)? = null

    @Volatile
    var latestSecondaryWindowBrightness: Float = DualScreenBrightnessMath.BRIGHTNESS_OVERRIDE_NONE

    @Volatile
    var latestSecondaryOledDimAlpha: Float = 0f

    fun shouldLaunchSecondaryHome(
        nowMs: Long,
        dualScreenAllowed: Boolean,
        manualSleepActive: Boolean,
        hasSecondaryDisplay: Boolean,
        isSecondaryResumed: Boolean = isSecondaryHomeResumed,
        isSuppressed: Boolean = suppressSecondaryHomeAutoLaunch,
        lastLaunchAtMs: Long = lastSecondaryHomeLaunchAtMs,
        cooldownMs: Long = SECONDARY_HOME_LAUNCH_COOLDOWN_MS
    ): Boolean {
        if (!dualScreenAllowed || manualSleepActive || !hasSecondaryDisplay) return false
        if (isSuppressed || isSecondaryResumed) return false
        if (lastLaunchAtMs > 0L && (nowMs - lastLaunchAtMs) < cooldownMs) return false
        return true
    }

    fun shouldBringMainToFront(
        nowMs: Long,
        isMainResumed: Boolean = isMainActivityResumed,
        lastBringAtMs: Long = lastMainBringToFrontAtMs,
        cooldownMs: Long = MAIN_BRING_TO_FRONT_COOLDOWN_MS
    ): Boolean {
        if (isMainResumed) return false
        if (lastBringAtMs > 0L && (nowMs - lastBringAtMs) < cooldownMs) return false
        return true
    }

    fun recordSecondaryHomeLaunch(nowMs: Long) {
        lastSecondaryHomeLaunchAtMs = nowMs
    }

    fun recordMainBringToFront(nowMs: Long) {
        lastMainBringToFrontAtMs = nowMs
    }

    fun notifySecondaryBrightness(windowBrightness: Float, oledDimAlpha: Float) {
        latestSecondaryWindowBrightness = windowBrightness
        latestSecondaryOledDimAlpha = oledDimAlpha
        onApplySecondaryWindowBrightness?.invoke(windowBrightness, oledDimAlpha)
    }

    fun resetForTesting() {
        isMainActivityResumed = false
        isSecondaryHomeResumed = false
        suppressSecondaryHomeAutoLaunch = false
        lastSecondaryHomeLaunchAtMs = 0L
        lastMainBringToFrontAtMs = 0L
        onSecondaryHomeWoke = null
        onSendSecondaryHomeToBack = null
        onApplySecondaryWindowBrightness = null
        latestSecondaryWindowBrightness = DualScreenBrightnessMath.BRIGHTNESS_OVERRIDE_NONE
        latestSecondaryOledDimAlpha = 0f
    }
}
