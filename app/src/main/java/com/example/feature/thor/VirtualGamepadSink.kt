package com.example.feature.thor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.feature.shell.NavDirection
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Live input bridge connecting the Portrait AYN Thor Virtual Controller Deck directly into
 * MainActivity's unified hardware gamepad pipeline (ControllerInputRouter, ControllerMotionEngine,
 * live Settings Controller Tester capture, and AYN Home/Reclaim).
 */
@Immutable
data class VirtualGamepadSink(
    val onButtonEvent: (keyCode: Int, isDown: Boolean) -> Unit = { _, _ -> },
    val onLeftStickChanged: (x: Float, y: Float) -> Unit = { _, _ -> },
    val onRightStickChanged: (x: Float, y: Float) -> Unit = { _, _ -> },
    val onTriggerChanged: (isLeft: Boolean, pressed: Boolean) -> Unit = { _, _ -> },
    val onAynHomeReclaimPressed: () -> Unit = {}
)

/**
 * Exact physical-aspect viewport dimensions for the 1:1 Portrait AYN Thor Test Rig.
 * - Top Screen: exact 16:9 (virtual 960x540dp / 1920x1080 @ 2.0x, fontScale = 1f)
 * - Companion Screen: exact 31:27 expanded across full frame width (virtual 620x540dp / 1240x1080 @ 2.0x, fontScale = 1f)
 * - Controller Deck: fills all remaining bottom height (0dp while IME soft keyboard is open)
 */
@Immutable
data class PortraitThorRigMetrics(
    val frameWidth: Dp,
    val topScreenHeight: Dp,
    val hingeHeight: Dp,
    val companionScreenHeight: Dp,
    val deckDividerHeight: Dp,
    val controllerDeckHeight: Dp
)

/**
 * Responsive ~20%-enlarged control dimensions for the Virtual AYN Thor Controller Deck,
 * derived continuously from the deck's measured width and height so controls never clip or collide.
 */
@Immutable
data class VirtualThorControlMetrics(
    val deckHorizontalPadding: Dp,
    val deckVerticalPadding: Dp,
    val bodyTopGap: Dp,
    val triggerWidth: Dp,
    val bumperWidth: Dp,
    val shoulderHeight: Dp,
    val centerBridgeWidth: Dp,
    val utilityPillWidth: Dp,
    val utilityPillHeight: Dp,
    val aynButtonSize: Dp,
    val stickSize: Dp,
    val dpadSize: Dp,
    val abxyClusterWidth: Dp,
    val abxyClusterHeight: Dp,
    val faceButtonVisualSize: Dp
)

/**
 * Pure geometry, viewport-scaling, and input-resolution math for the 1:1 Portrait AYN Thor Test Rig.
 * Unit-tested independently of Compose layout.
 */
object VirtualThorGeometry {
    /** Real AYN Thor 6.0" 1920x1080 (16:9) logical viewport at 2.0x handheld density. */
    const val TOP_VIRTUAL_WIDTH_DP: Float = 960f
    const val TOP_VIRTUAL_HEIGHT_DP: Float = 540f

    /** Real AYN Thor 3.92" 1240x1080 (31:27) logical viewport at 2.0x handheld density. */
    const val COMPANION_VIRTUAL_WIDTH_DP: Float = 620f
    const val COMPANION_VIRTUAL_HEIGHT_DP: Float = 540f

    const val PORTRAIT_RIG_MIN_ASPECT_RATIO: Float = 1.35f

    private const val TOP_HEIGHT_OVER_WIDTH: Float = 9f / 16f
    private const val COMPANION_HEIGHT_OVER_WIDTH: Float = 27f / 31f
    private const val COMBINED_SCREENS_HEIGHT_OVER_WIDTH: Float =
        TOP_HEIGHT_OVER_WIDTH + COMPANION_HEIGHT_OVER_WIDTH

    val HINGE_HEIGHT: Dp = 4.dp
    val DECK_DIVIDER_HEIGHT: Dp = 1.dp
    val MIN_CONTROLLER_DECK_HEIGHT: Dp = 188.dp

    fun isPortraitThorRigEligible(
        maxWidth: Dp,
        maxHeight: Dp,
        physicalHardwareSecondaryConnected: Boolean
    ): Boolean {
        return !physicalHardwareSecondaryConnected &&
            maxWidth < 600.dp &&
            maxHeight >= (maxWidth * PORTRAIT_RIG_MIN_ASPECT_RATIO)
    }

    /**
     * Computes exact 16:9 Top and full-width 31:27 Companion screen dimensions with zero aspect
     * distortion. On tall phones, the Virtual Thor Controller Deck expands to fill all remaining
     * bottom space; on unusually short portrait windows, both screens scale down proportionally
     * together (preserving exact 16:9 and 31:27) so the controller deck never squishes; when the
     * Android soft keyboard opens, the controller hides and both screens keep their exact unwarped
     * dimensions inside a vertically scrollable viewport.
     */
    fun computePortraitRigMetrics(
        availableWidth: Dp,
        availableHeight: Dp,
        isImeVisible: Boolean
    ): PortraitThorRigMetrics {
        val safeWidth = availableWidth.coerceAtLeast(240.dp)
        val safeHeight = availableHeight.coerceAtLeast(320.dp)

        if (isImeVisible) {
            return PortraitThorRigMetrics(
                frameWidth = safeWidth,
                topScreenHeight = safeWidth * TOP_HEIGHT_OVER_WIDTH,
                hingeHeight = HINGE_HEIGHT,
                companionScreenHeight = safeWidth * COMPANION_HEIGHT_OVER_WIDTH,
                deckDividerHeight = 0.dp,
                controllerDeckHeight = 0.dp
            )
        }

        val maxScreensBudget = (
            safeHeight - HINGE_HEIGHT - DECK_DIVIDER_HEIGHT - MIN_CONTROLLER_DECK_HEIGHT
            ).coerceAtLeast(120.dp)

        val fullWidthCombinedHeight = safeWidth * COMBINED_SCREENS_HEIGHT_OVER_WIDTH
        val resolvedFrameWidth = if (fullWidthCombinedHeight <= maxScreensBudget) {
            safeWidth
        } else {
            (maxScreensBudget / COMBINED_SCREENS_HEIGHT_OVER_WIDTH).coerceIn(160.dp, safeWidth)
        }

        val topHeight = resolvedFrameWidth * TOP_HEIGHT_OVER_WIDTH
        val companionHeight = resolvedFrameWidth * COMPANION_HEIGHT_OVER_WIDTH
        val controllerHeight = (
            safeHeight - topHeight - HINGE_HEIGHT - companionHeight - DECK_DIVIDER_HEIGHT
            ).coerceAtLeast(MIN_CONTROLLER_DECK_HEIGHT)

        return PortraitThorRigMetrics(
            frameWidth = resolvedFrameWidth,
            topScreenHeight = topHeight,
            hingeHeight = HINGE_HEIGHT,
            companionScreenHeight = companionHeight,
            deckDividerHeight = DECK_DIVIDER_HEIGHT,
            controllerDeckHeight = controllerHeight
        )
    }

    /**
     * Camera-zooms the real 960x540dp (16:9) AYN Thor Top Screen to [frameWidthPx] at stock 100% text scale.
     */
    fun topScreenDensity(frameWidthPx: Float): Density {
        val scaledDensity = (frameWidthPx / TOP_VIRTUAL_WIDTH_DP).coerceAtLeast(0.2f)
        return Density(density = scaledDensity, fontScale = 1f)
    }

    /**
     * Camera-zooms the real 620x540dp (31:27) AYN Thor Companion Screen across [frameWidthPx] at stock 100% text scale.
     */
    fun companionScreenDensity(frameWidthPx: Float): Density {
        val scaledDensity = (frameWidthPx / COMPANION_VIRTUAL_WIDTH_DP).coerceAtLeast(0.2f)
        return Density(density = scaledDensity, fontScale = 1f)
    }

    /**
     * Converts a touch offset relative to the fixed stick socket center into a clamped
     * normalized analog vector in [-1f, 1f] x [-1f, 1f] within the unit circle.
     */
    fun computeStickVector(dx: Float, dy: Float, maxRadiusPx: Float): Pair<Float, Float> {
        if (maxRadiusPx <= 0f) return 0f to 0f
        val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (distance < 0.001f) return 0f to 0f
        val clampedDist = distance.coerceAtMost(maxRadiusPx)
        val scale = (clampedDist / distance) / maxRadiusPx
        return (dx * scale).coerceIn(-1f, 1f) to (dy * scale).coerceIn(-1f, 1f)
    }

    /**
     * Resolves a touch offset relative to the PS Vita D-pad center into the dominant cardinal
     * direction, enabling seamless thumb-slide transitions without lifting the thumb.
     */
    fun computeDpadDirection(dx: Float, dy: Float, deadzoneRadiusPx: Float): NavDirection? {
        val distance = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (distance < deadzoneRadiusPx) return null
        return if (abs(dx) >= abs(dy)) {
            if (dx < 0f) NavDirection.LEFT else NavDirection.RIGHT
        } else {
            if (dy < 0f) NavDirection.UP else NavDirection.DOWN
        }
    }

    /**
     * Computes ~20% larger dimensions across all Virtual AYN Thor controls (shoulder bumpers/triggers,
     * Left/Right Hall-effect sticks, PS Vita D-pad, Nintendo ABXY diamond caps, and SELECT/AYN/START)
     * inside the existing deck bounds while guaranteeing zero vertical overflow or diagonal cap overlap.
     */
    fun computeControlMetrics(deckWidth: Dp, deckHeight: Dp): VirtualThorControlMetrics {
        val safeW = deckWidth.coerceAtLeast(320.dp)
        val safeH = deckHeight.coerceAtLeast(MIN_CONTROLLER_DECK_HEIGHT)

        // Normalized height interpolation t in [0f, 1f] across [205dp .. 285dp]
        val t = ((safeH.value - 205f) / 80f).coerceIn(0f, 1f)
        fun lerpDp(minVal: Float, maxVal: Float): Dp = (minVal + (maxVal - minVal) * t).dp

        val isNarrow = safeW < 375.dp
        val hPad = if (isNarrow) 5.dp else 6.dp
        val vPad = when {
            safeH < 200.dp -> 2.dp
            safeH < 245.dp -> 3.dp
            else -> 5.dp
        }
        val bodyTopGap = if (safeH < 205.dp) 1.dp else 2.dp

        // Top shoulder rail reserves 48dp accessible touch height
        val shoulderTouchRowHeight = 48.dp
        val shoulderHeight = lerpDp(34f, 38f)
        val triggerWidth = if (isNarrow) 58.dp else 62.dp
        val bumperWidth = if (isNarrow) 53.dp else 57.dp

        // Center utility bridge: SELECT · AYN · START (+20%)
        val centerBridgeWidth = if (isNarrow) 80.dp else 86.dp
        val utilityPillWidth = if (isNarrow) 70.dp else 74.dp
        val utilityPillHeight = lerpDp(30f, 33f)
        val aynButtonSize = lerpDp(49f, 54f)

        val bodyHeight = (safeH - shoulderTouchRowHeight - (vPad * 2) - bodyTopGap)
            .coerceAtLeast(126.dp)
        val sideColumnWidth = ((safeW - (hPad * 2) - centerBridgeWidth) / 2f)
            .coerceAtLeast(110.dp)

        // Target ~20% larger cluster sizes, then clamp strictly to bodyHeight & sideColumnWidth
        val verticalGap = 2.dp
        val maxClusterBudget = (bodyHeight - verticalGap).coerceAtLeast(124.dp)

        var desiredStick = lerpDp(75f, 102f).coerceAtMost(sideColumnWidth - 6.dp)
        var desiredDpad = lerpDp(86f, 115f).coerceAtMost(sideColumnWidth - 4.dp)
        var desiredAbxyHeight = lerpDp(88f, 116f)

        // Ensure Left column (Stick + D-Pad) fits cleanly inside maxClusterBudget
        if (desiredStick + desiredDpad > maxClusterBudget) {
            val scale = maxClusterBudget.value / (desiredStick.value + desiredDpad.value)
            desiredStick = (desiredStick.value * scale).dp
            desiredDpad = (desiredDpad.value * scale).dp
        }

        // Ensure Right column (ABXY Diamond + Right Stick) also fits cleanly with symmetric stickSize
        if (desiredAbxyHeight + desiredStick > maxClusterBudget) {
            val availableForAbxy = maxClusterBudget - desiredStick
            if (availableForAbxy >= 78.dp) {
                desiredAbxyHeight = availableForAbxy
            } else {
                val scale = maxClusterBudget.value / (desiredAbxyHeight.value + desiredStick.value)
                desiredAbxyHeight = (desiredAbxyHeight.value * scale).dp
                desiredStick = (desiredStick.value * scale).dp
            }
        }

        val abxyWidth = lerpDp(112f, 130f)
            .coerceAtMost(sideColumnWidth - 2.dp)
            .coerceAtLeast(desiredAbxyHeight)

        // Solve max non-overlapping circular cap size inside cardinal-aligned abxyWidth x desiredAbxyHeight:
        // Diagonal center distance = hypot((W - D)/2, (H - D)/2) >= D + 2.5dp
        // Vertical center distance = H - D >= D + 4dp -> D <= (H - 4)/2
        val rawFaceCap = lerpDp(38f, 46f)
        val maxVerticalCap = ((desiredAbxyHeight.value - 4f) / 2f).coerceAtLeast(32f)
        // Diagonal constraint: ((W - D)^2 + (H - D)^2) >= (2*(D + 2.5))^2
        var resolvedCap = rawFaceCap.value.coerceAtMost(maxVerticalCap)
        while (resolvedCap > 32f) {
            val diagDist = hypot(
                ((abxyWidth.value - resolvedCap) / 2f).toDouble(),
                ((desiredAbxyHeight.value - resolvedCap) / 2f).toDouble()
            ).toFloat()
            if (diagDist >= resolvedCap + 2.2f) break
            resolvedCap -= 0.5f
        }

        return VirtualThorControlMetrics(
            deckHorizontalPadding = hPad,
            deckVerticalPadding = vPad,
            bodyTopGap = bodyTopGap,
            triggerWidth = triggerWidth,
            bumperWidth = bumperWidth,
            shoulderHeight = shoulderHeight,
            centerBridgeWidth = centerBridgeWidth,
            utilityPillWidth = utilityPillWidth,
            utilityPillHeight = utilityPillHeight,
            aynButtonSize = aynButtonSize,
            stickSize = desiredStick,
            dpadSize = desiredDpad,
            abxyClusterWidth = abxyWidth,
            abxyClusterHeight = desiredAbxyHeight,
            faceButtonVisualSize = resolvedCap.dp
        )
    }
}
