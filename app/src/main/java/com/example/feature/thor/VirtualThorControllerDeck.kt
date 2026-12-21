package com.example.feature.thor

import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.shell.NavDirection
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.KoreCyan
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ThorChassisTop = Color(0xFF0A0D14)
private val ThorChassisBottom = Color(0xFF131926)
private val ThorButtonSurface = Color(0xFF1A202D)
private val ThorButtonPressed = Color(0xFF233247)
private val ThorRgbViolet = Color(0xFF7C4DFF)
private val ThorSubtleBevel = Color(0xFF283244)

/**
 * Authentic stacked virtual AYN Thor controller deck for phone-width Portrait mode.
 *
 * Physical layout matches the real AYN Thor:
 * - Top shoulder rail: L2 · L1 · [AYN THOR emblem] · R1 · R2
 * - Left cluster: Fixed-socket Hall-effect Left Stick (cyan→violet RGB ring, 2x tap L3) above PS Vita thumb-slide D-Pad
 * - Center bridge: SELECT · glowing AYN Quick Control button · START
 * - Right cluster: Nintendo-style ABXY diamond (X top, Y left, A right, B bottom) above Hall-effect Right Stick (2x tap R3)
 */
@Composable
fun VirtualThorControllerDeck(
    sink: VirtualGamepadSink,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ThorChassisTop, ThorChassisBottom)
                )
            )
            .testTag("virtual_thor_controller_deck")
    ) {
        val metrics = remember(maxWidth, maxHeight) {
            VirtualThorGeometry.computeControlMetrics(
                deckWidth = maxWidth,
                deckHeight = maxHeight
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = metrics.deckHorizontalPadding,
                    vertical = metrics.deckVerticalPadding
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top Shoulder & Trigger Rail: L2 / L1 · AYN THOR · R1 / R2
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VirtualShoulderButton(
                        label = "L2",
                        contentDesc = "Virtual L2 Trigger",
                        testTag = "thor_btn_l2",
                        isTrigger = true,
                        visualWidth = metrics.triggerWidth,
                        visualHeight = metrics.shoulderHeight,
                        onPressedChange = { down ->
                            if (down) {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                            sink.onTriggerChanged(true, down)
                        }
                    )
                    VirtualShoulderButton(
                        label = "L1",
                        contentDesc = "Virtual L1 Bumper",
                        testTag = "thor_btn_l1",
                        isTrigger = false,
                        visualWidth = metrics.bumperWidth,
                        visualHeight = metrics.shoulderHeight,
                        onPressedChange = { down ->
                            sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_L1, down)
                        }
                    )
                }

                // Subtle sculpted AYN Thor deck emblem
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(KoreCyan.copy(alpha = 0.85f))
                    )
                    Text(
                        text = "AYN THOR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White.copy(alpha = 0.48f),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VirtualShoulderButton(
                        label = "R1",
                        contentDesc = "Virtual R1 Bumper",
                        testTag = "thor_btn_r1",
                        isTrigger = false,
                        visualWidth = metrics.bumperWidth,
                        visualHeight = metrics.shoulderHeight,
                        onPressedChange = { down ->
                            sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_R1, down)
                        }
                    )
                    VirtualShoulderButton(
                        label = "R2",
                        contentDesc = "Virtual R2 Trigger",
                        testTag = "thor_btn_r2",
                        isTrigger = true,
                        visualWidth = metrics.triggerWidth,
                        visualHeight = metrics.shoulderHeight,
                        onPressedChange = { down ->
                            if (down) {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                            sink.onTriggerChanged(false, down)
                        }
                    )
                }
            }

            // 2. Main 3-Column Deck Body: Left (L-Stick + Vita D-Pad) · Center (SEL / AYN / STA) · Right (ABXY + R-Stick)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = metrics.bodyTopGap),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left Cluster: Hall-Effect Left Analog Stick (top) + PS Vita D-Pad (bottom)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    VirtualHallEffectStick(
                        label = "L",
                        contentDesc = "Virtual Left Analog Stick, double-tap for L3",
                        testTag = "thor_left_stick",
                        size = metrics.stickSize,
                        onAxesChanged = sink.onLeftStickChanged,
                        onStickDoubleTapClick = {
                            HapticHelper.performConfirmClick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            scope.launch {
                                sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_THUMBL, true)
                                delay(90L)
                                sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_THUMBL, false)
                            }
                        }
                    )
                    VirtualVitaDpad(
                        size = metrics.dpadSize,
                        onDirectionChanged = { prev, next ->
                            if (prev != null) {
                                sink.onButtonEvent(prev.toKeyCode(), false)
                            }
                            if (next != null) {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                sink.onButtonEvent(next.toKeyCode(), true)
                            }
                        }
                    )
                }

                // Center Utility Bridge: SELECT · glowing AYN Home Reclaim Button · START
                Column(
                    modifier = Modifier
                        .width(metrics.centerBridgeWidth)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    VirtualUtilityPill(
                        label = "SELECT",
                        contentDesc = "Virtual Select Button",
                        testTag = "thor_btn_select",
                        visualWidth = metrics.utilityPillWidth,
                        visualHeight = metrics.utilityPillHeight,
                        onPressedChange = { down ->
                            if (down) {
                                HapticHelper.performConfirmClick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            }
                            sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_SELECT, down)
                        }
                    )

                    VirtualAynQuickButton(
                        visualSize = metrics.aynButtonSize,
                        onClick = {
                            HapticHelper.performConfirmClick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            sink.onAynHomeReclaimPressed()
                        }
                    )

                    VirtualUtilityPill(
                        label = "START",
                        contentDesc = "Virtual Start Button",
                        testTag = "thor_btn_start",
                        visualWidth = metrics.utilityPillWidth,
                        visualHeight = metrics.utilityPillHeight,
                        onPressedChange = { down ->
                            if (down) {
                                HapticHelper.performConfirmClick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            }
                            sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_START, down)
                        }
                    )
                }

                // Right Cluster: Authentic Nintendo-style ABXY Diamond (top) + Hall-Effect Right Analog Stick (bottom)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    VirtualNintendoAbxyDiamond(
                        clusterWidth = metrics.abxyClusterWidth,
                        clusterHeight = metrics.abxyClusterHeight,
                        buttonVisualSize = metrics.faceButtonVisualSize,
                        onButtonEvent = { keyCode, down ->
                            if (down) {
                                when (keyCode) {
                                    KeyEvent.KEYCODE_BUTTON_X -> {
                                        HapticHelper.performFavoritePulse(context, hapticsEnabled)
                                    }
                                    else -> {
                                        HapticHelper.performConfirmClick(context, hapticsEnabled)
                                    }
                                }
                            }
                            sink.onButtonEvent(keyCode, down)
                        }
                    )

                    VirtualHallEffectStick(
                        label = "R",
                        contentDesc = "Virtual Right Analog Stick, double-tap for R3",
                        testTag = "thor_right_stick",
                        size = metrics.stickSize,
                        onAxesChanged = sink.onRightStickChanged,
                        onStickDoubleTapClick = {
                            HapticHelper.performConfirmClick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            scope.launch {
                                sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_THUMBR, true)
                                delay(90L)
                                sink.onButtonEvent(KeyEvent.KEYCODE_BUTTON_THUMBR, false)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualShoulderButton(
    label: String,
    contentDesc: String,
    testTag: String,
    isTrigger: Boolean,
    visualWidth: Dp,
    visualHeight: Dp,
    onPressedChange: (Boolean) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "shoulder_scale_$label"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    onPressedChange(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.id == down.id }
                            if (active == null || !active.pressed) {
                                active?.consume()
                                break
                            }
                            active.consume()
                        }
                    } finally {
                        isPressed = false
                        onPressedChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = if (isPressed) ThorButtonPressed else ThorButtonSurface,
            shape = RoundedCornerShape(if (isTrigger) 13.dp else 10.dp),
            border = BorderStroke(
                width = if (isPressed) 1.6.dp else 1.1.dp,
                color = if (isPressed) KoreCyan else ThorSubtleBevel
            ),
            modifier = Modifier
                .scale(scale)
                .width(visualWidth)
                .height(visualHeight)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isPressed) KoreCyan else Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun VirtualUtilityPill(
    label: String,
    contentDesc: String,
    testTag: String,
    visualWidth: Dp,
    visualHeight: Dp,
    onPressedChange: (Boolean) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "util_scale_$label"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    onPressedChange(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.id == down.id }
                            if (active == null || !active.pressed) {
                                active?.consume()
                                break
                            }
                            active.consume()
                        }
                    } finally {
                        isPressed = false
                        onPressedChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = if (isPressed) ThorButtonPressed else ThorButtonSurface,
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(
                width = if (isPressed) 1.5.dp else 1.1.dp,
                color = if (isPressed) KoreCyan else ThorSubtleBevel
            ),
            modifier = Modifier
                .scale(scale)
                .width(visualWidth)
                .height(visualHeight)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isPressed) KoreCyan else Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun VirtualAynQuickButton(
    visualSize: Dp,
    onClick: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "ayn_button_scale"
    )

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("thor_btn_ayn")
            .semantics {
                contentDescription = "Virtual AYN Home Reclaim Button"
                role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.id == down.id }
                            if (active == null || !active.pressed) {
                                active?.consume()
                                break
                            }
                            active.consume()
                        }
                        onClick()
                    } finally {
                        isPressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .scale(scale)
                .size(visualSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isPressed) KoreCyan.copy(alpha = 0.42f) else KoreCyan.copy(alpha = 0.22f),
                            ThorButtonSurface
                        )
                    )
                )
                .border(
                    width = if (isPressed) 2.2.dp else 1.6.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(KoreCyan, ThorRgbViolet)
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "AYN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    letterSpacing = 0.9.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Fixed-socket Hall-effect virtual analog thumbstick with fixed electric cyan RGB ring
 * that shifts smoothly toward violet in the tilt direction, plus double-tap L3/R3 click.
 */
@Composable
private fun VirtualHallEffectStick(
    label: String,
    contentDesc: String,
    testTag: String,
    size: Dp,
    onAxesChanged: (Float, Float) -> Unit,
    onStickDoubleTapClick: () -> Unit
) {
    var rawX by remember { mutableFloatStateOf(0f) }
    var rawY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastTapUpMs by remember { mutableLongStateOf(0L) }
    var clickFlashActive by remember { mutableStateOf(false) }

    LaunchedEffect(clickFlashActive) {
        if (clickFlashActive) {
            delay(180L)
            clickFlashActive = false
        }
    }

    val visualX by animateFloatAsState(
        targetValue = rawX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "stick_x_$label"
    )
    val visualY by animateFloatAsState(
        targetValue = rawY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMediumLow
        ),
        label = "stick_y_$label"
    )

    Box(
        modifier = Modifier
            .size(size)
            .testTag(testTag)
            .semantics { contentDescription = contentDesc }
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val maxTravel = this.size.width * 0.30f
                    isDragging = true
                    var maxDisplacement = 0f

                    fun updateFromOffset(pos: Offset) {
                        val (nx, ny) = VirtualThorGeometry.computeStickVector(
                            dx = pos.x - center.x,
                            dy = pos.y - center.y,
                            maxRadiusPx = maxTravel
                        )
                        val mag = hypot(nx.toDouble(), ny.toDouble()).toFloat()
                        if (mag > maxDisplacement) maxDisplacement = mag
                        rawX = nx
                        rawY = ny
                        onAxesChanged(nx, ny)
                    }

                    updateFromOffset(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.id == down.id }
                            if (active == null || !active.pressed) {
                                active?.consume()
                                break
                            }
                            active.consume()
                            updateFromOffset(active.position)
                        }
                    } finally {
                        isDragging = false
                        rawX = 0f
                        rawY = 0f
                        onAxesChanged(0f, 0f)
                        if (maxDisplacement < 0.35f) {
                            val now = SystemClock.uptimeMillis()
                            if (now - lastTapUpMs in 40L..320L) {
                                lastTapUpMs = 0L
                                clickFlashActive = true
                                onStickDoubleTapClick()
                            } else {
                                lastTapUpMs = now
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = (this.size.minDimension / 2f) - 4.dp.toPx()
            val maxTravel = this.size.minDimension * 0.28f
            val tiltMagnitude = hypot(visualX.toDouble(), visualY.toDouble()).toFloat().coerceIn(0f, 1f)
            val tiltAngle = atan2(visualY.toDouble(), visualX.toDouble()).toFloat()

            // Outer recessed socket housing
            drawCircle(
                color = Color(0xFF070A10),
                radius = outerRadius + 2.dp.toPx(),
                center = center
            )

            // Fixed Electric Cyan RGB ring with dynamic Violet tilt shift toward deflection direction
            val shiftFocus = Offset(
                x = center.x + cos(tiltAngle) * outerRadius * (0.45f + 0.55f * tiltMagnitude),
                y = center.y + sin(tiltAngle) * outerRadius * (0.45f + 0.55f * tiltMagnitude)
            )
            val ringAlpha = when {
                clickFlashActive -> 1f
                tiltMagnitude > 0.08f -> 0.72f + 0.28f * tiltMagnitude
                else -> 0.58f
            }
            val rgbBrush = Brush.radialGradient(
                colors = listOf(
                    if (clickFlashActive) Color.White else ThorRgbViolet.copy(alpha = (0.35f + 0.65f * tiltMagnitude).coerceAtMost(1f)),
                    KoreCyan.copy(alpha = ringAlpha),
                    KoreCyan.copy(alpha = ringAlpha * 0.45f)
                ),
                center = if (tiltMagnitude > 0.08f) shiftFocus else center,
                radius = outerRadius * 1.45f
            )
            drawCircle(
                brush = rgbBrush,
                radius = outerRadius,
                center = center,
                style = Stroke(width = if (clickFlashActive) 4.dp.toPx() else 2.8.dp.toPx())
            )

            // Subtle ambient RGB inner glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (tiltMagnitude > 0.2f) ThorRgbViolet else KoreCyan).copy(alpha = 0.14f + 0.14f * tiltMagnitude),
                        Color.Transparent
                    ),
                    center = shiftFocus,
                    radius = outerRadius
                ),
                radius = outerRadius - 2.dp.toPx(),
                center = center
            )

            // Moving concave Hall-effect thumbstick cap (58% ratio for fuller tactile thumb surface)
            val capCenter = Offset(
                x = center.x + visualX * maxTravel,
                y = center.y + visualY * maxTravel
            )
            val capRadius = outerRadius * 0.58f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF283246), Color(0xFF141A26)),
                    center = Offset(capCenter.x - capRadius * 0.22f, capCenter.y - capRadius * 0.22f),
                    radius = capRadius * 1.35f
                ),
                radius = capRadius,
                center = capCenter
            )
            drawCircle(
                color = if (tiltMagnitude > 0.1f || clickFlashActive) {
                    KoreCyan.copy(alpha = 0.75f)
                } else {
                    Color.White.copy(alpha = 0.22f)
                },
                radius = capRadius,
                center = capCenter,
                style = Stroke(width = 1.4.dp.toPx())
            )
            // Inner concave grip ring
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = capRadius * 0.62f,
                center = capCenter,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * PS Vita-style glossy 4-way D-pad supporting smooth thumb-slide transitions across directions
 * without lifting the thumb.
 */
@Composable
private fun VirtualVitaDpad(
    size: Dp,
    onDirectionChanged: (previous: NavDirection?, current: NavDirection?) -> Unit
) {
    var activeDir by remember { mutableStateOf<NavDirection?>(null) }

    Box(
        modifier = Modifier
            .size(size)
            .testTag("thor_dpad")
            .semantics { contentDescription = "Virtual PS Vita Style D-Pad" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val deadzone = minOf(this.size.width, this.size.height) * 0.11f

                    fun updateDir(pos: Offset) {
                        val next = VirtualThorGeometry.computeDpadDirection(
                            dx = pos.x - center.x,
                            dy = pos.y - center.y,
                            deadzoneRadiusPx = deadzone
                        )
                        if (next != activeDir) {
                            val prev = activeDir
                            activeDir = next
                            onDirectionChanged(prev, next)
                        }
                    }

                    updateDir(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.id == down.id }
                            if (active == null || !active.pressed) {
                                active?.consume()
                                break
                            }
                            active.consume()
                            updateDir(active.position)
                        }
                    } finally {
                        val prev = activeDir
                        activeDir = null
                        if (prev != null) {
                            onDirectionChanged(prev, null)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val armThickness = w * 0.36f
            val corner = CornerRadius(9.dp.toPx(), 9.dp.toPx())

            // Recessed circular Vita D-pad dish
            drawCircle(
                color = Color(0xFF070A10),
                radius = (this.size.minDimension / 2f) - 2.dp.toPx(),
                center = Offset(w / 2f, h / 2f)
            )

            // Vertical bar
            drawRoundRect(
                color = ThorButtonSurface,
                topLeft = Offset((w - armThickness) / 2f, 4.dp.toPx()),
                size = Size(armThickness, h - 8.dp.toPx()),
                cornerRadius = corner
            )
            // Horizontal bar
            drawRoundRect(
                color = ThorButtonSurface,
                topLeft = Offset(4.dp.toPx(), (h - armThickness) / 2f),
                size = Size(w - 8.dp.toPx(), armThickness),
                cornerRadius = corner
            )

            // Active directional highlight
            val highlightColor = KoreCyan.copy(alpha = 0.45f)
            when (activeDir) {
                NavDirection.UP -> drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset((w - armThickness) / 2f, 4.dp.toPx()),
                    size = Size(armThickness, h * 0.42f),
                    cornerRadius = corner
                )
                NavDirection.DOWN -> drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset((w - armThickness) / 2f, h * 0.58f - 4.dp.toPx()),
                    size = Size(armThickness, h * 0.42f),
                    cornerRadius = corner
                )
                NavDirection.LEFT -> drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(4.dp.toPx(), (h - armThickness) / 2f),
                    size = Size(w * 0.42f, armThickness),
                    cornerRadius = corner
                )
                NavDirection.RIGHT -> drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(w * 0.58f - 4.dp.toPx(), (h - armThickness) / 2f),
                    size = Size(w * 0.42f, armThickness),
                    cornerRadius = corner
                )
                null -> Unit
            }

            // Crisp outer cross outline + Vita center pivot dimple
            drawCircle(
                color = Color(0xFF0C1018),
                radius = armThickness * 0.28f,
                center = Offset(w / 2f, h / 2f)
            )
            drawCircle(
                color = if (activeDir != null) KoreCyan.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.16f),
                radius = armThickness * 0.28f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * Authentic AYN Thor Nintendo-printed ABXY face button diamond emitting raw positional Android HID
 * gamepad keycodes (matching real physical Thor hardware so Nintendo vs. Xbox layout settings work live):
 * - Top cap ("X" / North) -> KEYCODE_BUTTON_Y
 * - Left cap ("Y" / West) -> KEYCODE_BUTTON_X
 * - Right cap ("A" / East) -> KEYCODE_BUTTON_B
 * - Bottom cap ("B" / South) -> KEYCODE_BUTTON_A
 */
@Composable
private fun VirtualNintendoAbxyDiamond(
    clusterWidth: Dp,
    clusterHeight: Dp,
    buttonVisualSize: Dp,
    onButtonEvent: (keyCode: Int, isDown: Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .width(clusterWidth)
            .height(clusterHeight)
            .testTag("thor_abxy_diamond")
    ) {
        // Top cap ("X" / North) -> raw positional KEYCODE_BUTTON_Y
        VirtualFaceButton(
            label = "X",
            contentDesc = "Virtual X Top Button",
            testTag = "thor_btn_x",
            visualSize = buttonVisualSize,
            visualAlignment = Alignment.TopCenter,
            accentColor = KoreCyan,
            modifier = Modifier.align(Alignment.TopCenter),
            onPressedChange = { down -> onButtonEvent(KeyEvent.KEYCODE_BUTTON_Y, down) }
        )
        // Left cap ("Y" / West) -> raw positional KEYCODE_BUTTON_X
        VirtualFaceButton(
            label = "Y",
            contentDesc = "Virtual Y Left Button",
            testTag = "thor_btn_y",
            visualSize = buttonVisualSize,
            visualAlignment = Alignment.CenterStart,
            accentColor = Color(0xFFFFD54F),
            modifier = Modifier.align(Alignment.CenterStart),
            onPressedChange = { down -> onButtonEvent(KeyEvent.KEYCODE_BUTTON_X, down) }
        )
        // Right cap ("A" / East) -> raw positional KEYCODE_BUTTON_B
        VirtualFaceButton(
            label = "A",
            contentDesc = "Virtual A Right Button",
            testTag = "thor_btn_a",
            visualSize = buttonVisualSize,
            visualAlignment = Alignment.CenterEnd,
            accentColor = CloudEmerald,
            modifier = Modifier.align(Alignment.CenterEnd),
            onPressedChange = { down -> onButtonEvent(KeyEvent.KEYCODE_BUTTON_B, down) }
        )
        // Bottom cap ("B" / South) -> raw positional KEYCODE_BUTTON_A
        VirtualFaceButton(
            label = "B",
            contentDesc = "Virtual B Bottom Button",
            testTag = "thor_btn_b",
            visualSize = buttonVisualSize,
            visualAlignment = Alignment.BottomCenter,
            accentColor = Color(0xFFFF6E6E),
            modifier = Modifier.align(Alignment.BottomCenter),
            onPressedChange = { down -> onButtonEvent(KeyEvent.KEYCODE_BUTTON_A, down) }
        )
    }
}

@Composable
private fun VirtualFaceButton(
    label: String,
    contentDesc: String,
    testTag: String,
    visualSize: Dp,
    visualAlignment: Alignment,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onPressedChange: (Boolean) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "face_scale_$label"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .pointerInput(label) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    isPressed = true
                    onPressedChange(true)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.id == down.id }
                            if (active == null || !active.pressed) {
                                active?.consume()
                                break
                            }
                            active.consume()
                        }
                    } finally {
                        isPressed = false
                        onPressedChange(false)
                    }
                }
            },
        contentAlignment = visualAlignment
    ) {
        Box(
            modifier = Modifier
                .scale(scale)
                .size(visualSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = if (isPressed) {
                            listOf(accentColor.copy(alpha = 0.44f), ThorButtonPressed)
                        } else {
                            listOf(Color(0xFF262F42), Color(0xFF141A26))
                        }
                    )
                )
                .border(
                    width = if (isPressed) 2.dp else 1.25.dp,
                    color = if (isPressed) accentColor else ThorSubtleBevel,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = if (isPressed) accentColor else Color.White.copy(alpha = 0.94f),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun NavDirection.toKeyCode(): Int = when (this) {
    NavDirection.UP -> KeyEvent.KEYCODE_DPAD_UP
    NavDirection.DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
    NavDirection.LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
    NavDirection.RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
}
