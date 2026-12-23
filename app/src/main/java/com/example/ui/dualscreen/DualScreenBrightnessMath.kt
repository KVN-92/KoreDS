package com.example.ui.dualscreen

/**
 * Computed brightness targets for KoreDS's primary (Display 0) and secondary (Display 1) windows.
 *
 * When Split mode is active in dual-screen mode, the hardware backlight is set to the brighter
 * screen's level ([systemHardwareLevel]), each window receives its own `screenBrightness` override
 * for firmware with independent backlights, and the dimmer panel also receives a non-touch-blocking
 * pure-black AMOLED overlay ([primaryOledDimAlpha] / [secondaryOledDimAlpha]) so independent
 * dimming works even when device firmware links both physical backlights together.
 */
data class DualScreenBrightnessPlan(
    val isSplitActive: Boolean,
    val systemHardwareLevel: Int,
    val topScreenLevel: Int,
    val bottomScreenLevel: Int,
    val primaryWindowBrightness: Float,
    val secondaryWindowBrightness: Float,
    val primaryOledDimAlpha: Float,
    val secondaryOledDimAlpha: Float
)

object DualScreenBrightnessMath {
    const val MIN_LEVEL = 10
    const val MAX_LEVEL = 255
    const val MAX_OLED_DIM_ALPHA = 0.82f
    const val BRIGHTNESS_OVERRIDE_NONE = -1f

    fun levelToPercent(level: Int): Int =
        ((level.coerceIn(MIN_LEVEL, MAX_LEVEL) / MAX_LEVEL.toFloat()) * 100f)
            .toInt()
            .coerceIn(4, 100)

    fun percentToLevel(percent: Int): Int =
        ((percent.coerceIn(4, 100) / 100f) * MAX_LEVEL.toFloat())
            .toInt()
            .coerceIn(MIN_LEVEL, MAX_LEVEL)

    fun compute(
        isDualScreenActive: Boolean,
        isSplitEnabled: Boolean,
        syncedBrightnessLevel: Int,
        topScreenBrightness: Int,
        bottomScreenBrightness: Int,
        swapScreens: Boolean = false
    ): DualScreenBrightnessPlan {
        val clampedSynced = syncedBrightnessLevel.coerceIn(MIN_LEVEL, MAX_LEVEL)
        val clampedTop = topScreenBrightness.coerceIn(MIN_LEVEL, MAX_LEVEL)
        val clampedBottom = bottomScreenBrightness.coerceIn(MIN_LEVEL, MAX_LEVEL)

        if (!isDualScreenActive || !isSplitEnabled) {
            return DualScreenBrightnessPlan(
                isSplitActive = false,
                systemHardwareLevel = clampedSynced,
                topScreenLevel = clampedSynced,
                bottomScreenLevel = clampedSynced,
                primaryWindowBrightness = BRIGHTNESS_OVERRIDE_NONE,
                secondaryWindowBrightness = BRIGHTNESS_OVERRIDE_NONE,
                primaryOledDimAlpha = 0f,
                secondaryOledDimAlpha = 0f
            )
        }

        val bright = maxOf(clampedTop, clampedBottom)
        val primaryLevel = if (swapScreens) clampedBottom else clampedTop
        val secondaryLevel = if (swapScreens) clampedTop else clampedBottom

        val primaryDim = if (primaryLevel < bright) {
            (((bright - primaryLevel).toFloat() / bright.toFloat()) * MAX_OLED_DIM_ALPHA)
                .coerceIn(0f, MAX_OLED_DIM_ALPHA)
        } else {
            0f
        }
        val secondaryDim = if (secondaryLevel < bright) {
            (((bright - secondaryLevel).toFloat() / bright.toFloat()) * MAX_OLED_DIM_ALPHA)
                .coerceIn(0f, MAX_OLED_DIM_ALPHA)
        } else {
            0f
        }

        return DualScreenBrightnessPlan(
            isSplitActive = true,
            systemHardwareLevel = bright,
            topScreenLevel = clampedTop,
            bottomScreenLevel = clampedBottom,
            primaryWindowBrightness = (primaryLevel / MAX_LEVEL.toFloat()).coerceIn(0.04f, 1.0f),
            secondaryWindowBrightness = (secondaryLevel / MAX_LEVEL.toFloat()).coerceIn(0.04f, 1.0f),
            primaryOledDimAlpha = primaryDim,
            secondaryOledDimAlpha = secondaryDim
        )
    }
}
