package com.example.system

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.Window
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AppRefreshRate(val hz: Float, val label: String) {
    HZ_30(30f, "30 Hz"),
    HZ_60(60f, "60 Hz"),
    HZ_120(120f, "120 Hz")
}

data class DisplayModeCandidate(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float
)

object RefreshRateController {

    fun selectBestDisplayModeId(
        modes: List<DisplayModeCandidate>,
        currentWidth: Int,
        currentHeight: Int,
        targetHz: Float
    ): Int? {
        if (modes.isEmpty()) return null
        val sameResModes = modes.filter {
            it.physicalWidth == currentWidth && it.physicalHeight == currentHeight
        }.ifEmpty { modes }

        if (targetHz <= 31f) {
            val nativeLow = sameResModes
                .filter { it.refreshRate in 24f..35f }
                .minByOrNull { abs(it.refreshRate - targetHz) }
            if (nativeLow != null) return nativeLow.modeId

            // Prefer 60Hz (clean 2x multiple of 30Hz) over 120Hz to maximize battery efficiency
            val clean60 = sameResModes
                .filter { it.refreshRate in 55f..65f }
                .minByOrNull { abs(it.refreshRate - 60f) }
            if (clean60 != null) return clean60.modeId

            return sameResModes.minByOrNull { it.refreshRate }?.modeId
        }

        // For 60Hz or 120Hz, pick the mode closest to targetHz without exceeding targetHz + 2Hz when possible
        val atOrBelowTarget = sameResModes.filter { it.refreshRate <= targetHz + 2f }
        val pool = atOrBelowTarget.ifEmpty { sameResModes }
        return pool.minByOrNull { abs(it.refreshRate - targetHz) }?.modeId
    }

    fun applyToWindow(window: Window?, targetRate: AppRefreshRate, explicitDisplay: Display? = null) {
        if (window == null) return
        runCatching {
            val display = explicitDisplay ?: resolveDisplay(window)
            val attrs = window.attributes
            if (display != null) {
                val activeMode = display.mode
                val candidates = display.supportedModes.map {
                    DisplayModeCandidate(
                        modeId = it.modeId,
                        physicalWidth = it.physicalWidth,
                        physicalHeight = it.physicalHeight,
                        refreshRate = it.refreshRate
                    )
                }
                val bestModeId = selectBestDisplayModeId(
                    modes = candidates,
                    currentWidth = activeMode.physicalWidth,
                    currentHeight = activeMode.physicalHeight,
                    targetHz = targetRate.hz
                )
                if (bestModeId != null) {
                    attrs.preferredDisplayModeId = bestModeId
                }
            }

            attrs.preferredRefreshRate = targetRate.hz
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                // Keep 30Hz/60Hz battery modes from jumping back to 120Hz on every touch
                attrs.setFrameRateBoostOnTouchEnabled(targetRate == AppRefreshRate.HZ_120)
            }
            window.attributes = attrs
        }
    }

    fun readSupportedRefreshRatesSummary(context: Context): String {
        val display = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display
            } else {
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                dm?.getDisplay(Display.DEFAULT_DISPLAY)
            }
        }.getOrNull() ?: return "60Hz"

        val distinctRates = runCatching {
            val current = display.mode
            display.supportedModes
                .filter {
                    it.physicalWidth == current.physicalWidth &&
                        it.physicalHeight == current.physicalHeight
                }
                .map { it.refreshRate.roundToInt() }
                .filter { it > 0 }
                .distinct()
                .sorted()
        }.getOrDefault(emptyList())

        return if (distinctRates.isEmpty()) {
            "60Hz"
        } else {
            distinctRates.joinToString(" • ") { "${it}Hz" }
        }
    }

    private fun resolveDisplay(window: Window): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { window.context.display }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            runCatching { window.windowManager.defaultDisplay }.getOrNull()
        }
    }
}
