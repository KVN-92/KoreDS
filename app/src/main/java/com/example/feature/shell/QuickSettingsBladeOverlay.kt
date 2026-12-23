package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FaceButtonLayout
import com.example.service.CompanionMediaState
import com.example.service.CompanionNotificationItem
import com.example.system.DeviceQuickStatus
import com.example.system.HardwareTelemetrySnapshot
import com.example.system.SystemPermissionState
import com.example.ui.components.KorePercentageBatteryIcon
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Semantics property exposing which Quick Settings Blade control currently holds controller focus.
 */
val BladeItemFocusedKey = SemanticsPropertyKey<Boolean>("BladeItemFocused")

/**
 * Razor-thin right-edge notification light matching [PrimaryEdgeProgressOverlay]'s
 * 2.5dp neon line + 6dp inward glow bloom:
 * 1. On each brand-new notification arrival ([notificationEdgePulseTick] increment), fires a
 *    very quick `up -> down -> up` sweep (~660ms total) along the right bezel.
 * 2. While [hasUnreadNotifications] remains true (until the user opens the Quick Settings Blade
 *    or deletes/clears all notifications), keeps the top-right corner lit with a slow breathing pulse.
 */
@Composable
fun RightEdgeNotificationLight(
    hasUnreadNotifications: Boolean,
    notificationEdgePulseTick: Int,
    modifier: Modifier = Modifier
) {
    val osTheme = LocalKoreOsTheme.current
    val osAccent = osTheme.accent
    val reduceMotion = osTheme.reduceMotion
    val sweepPosition = remember { Animatable(0f) } // 0f = top, 1f = bottom
    var isSweeping by remember { mutableStateOf(false) }

    LaunchedEffect(notificationEdgePulseTick) {
        if (notificationEdgePulseTick > 0) {
            isSweeping = true
            sweepPosition.snapTo(1f)
            // Fast up -> down -> up notification alert sweep
            sweepPosition.animateTo(0f, animationSpec = tween(210, easing = FastOutSlowInEasing))
            sweepPosition.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
            sweepPosition.animateTo(0f, animationSpec = tween(210, easing = FastOutSlowInEasing))
            isSweeping = false
        }
    }

    if (!isSweeping && !hasUnreadNotifications) return

    val slowPulseAlphaState: androidx.compose.runtime.State<Float>? = if (!reduceMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "top_right_notif_pulse")
        infiniteTransition.animateFloat(
            initialValue = 0.30f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "top_right_notif_alpha"
        )
    } else {
        null
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("right_edge_notification_light")
    ) {
        val barWidthPx = 2.5.dp.toPx()
        val glowWidthPx = 6.dp.toPx()
        val rightX = size.width

        if (isSweeping) {
            val cometLen = (size.height * 0.30f).coerceIn(72.dp.toPx(), 180.dp.toPx())
            val centerY = sweepPosition.value * size.height
            val startY = (centerY - cometLen * 0.5f).coerceIn(0f, size.height)
            val endY = (centerY + cometLen * 0.5f).coerceIn(0f, size.height)
            val segHeight = (endY - startY).coerceAtLeast(1f)

            // Inward-left soft glow bloom
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, osAccent.copy(alpha = 0.65f)),
                    startX = (rightX - barWidthPx - glowWidthPx).coerceAtLeast(0f),
                    endX = rightX - barWidthPx
                ),
                topLeft = Offset((rightX - barWidthPx - glowWidthPx).coerceAtLeast(0f), startY),
                size = Size(glowWidthPx, segHeight)
            )
            // Crisp vertical comet core
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        osAccent.copy(alpha = 0f),
                        Color.White,
                        osAccent,
                        osAccent.copy(alpha = 0f)
                    ),
                    startY = startY,
                    endY = endY
                ),
                topLeft = Offset(rightX - barWidthPx, startY),
                size = Size(barWidthPx, segHeight)
            )
        } else if (hasUnreadNotifications) {
            val slowPulseAlpha = slowPulseAlphaState?.value ?: 0.72f
            // Persistent slow-breathing top-right corner beacon (vertical + subtle top-edge corner wrap)
            val verticalSpan = (size.height * 0.17f).coerceIn(48.dp.toPx(), 96.dp.toPx())
            val horizontalSpan = (size.width * 0.08f).coerceIn(36.dp.toPx(), 72.dp.toPx())

            // Right bezel top-corner glow bloom
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, osAccent.copy(alpha = 0.55f * slowPulseAlpha)),
                    startX = (rightX - barWidthPx - glowWidthPx).coerceAtLeast(0f),
                    endX = rightX - barWidthPx
                ),
                topLeft = Offset((rightX - barWidthPx - glowWidthPx).coerceAtLeast(0f), 0f),
                size = Size(glowWidthPx, verticalSpan)
            )
            // Right bezel top-corner razor core fading downward
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = slowPulseAlpha),
                        osAccent.copy(alpha = 0.92f * slowPulseAlpha),
                        osAccent.copy(alpha = 0f)
                    ),
                    startY = 0f,
                    endY = verticalSpan
                ),
                topLeft = Offset(rightX - barWidthPx, 0f),
                size = Size(barWidthPx, verticalSpan)
            )
            // Subtle top-right corner wrap along top bezel
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        osAccent.copy(alpha = 0f),
                        osAccent.copy(alpha = 0.85f * slowPulseAlpha),
                        Color.White.copy(alpha = slowPulseAlpha)
                    ),
                    startX = (rightX - horizontalSpan).coerceAtLeast(0f),
                    endX = rightX
                ),
                topLeft = Offset((rightX - horizontalSpan).coerceAtLeast(0f), 0f),
                size = Size(horizontalSpan, barWidthPx)
            )
        }
    }
}

private sealed class BladeFocusTarget {
    data object Brightness : BladeFocusTarget()
    data object TopBrightness : BladeFocusTarget()
    data object BottomBrightness : BladeFocusTarget()
    data object Volume : BladeFocusTarget()
    data object ToggleSwap : BladeFocusTarget()
    data object ToggleSleep : BladeFocusTarget()
    data object ToggleBluetooth : BladeFocusTarget()
    data object ToggleWifi : BladeFocusTarget()
    data object ToggleDnd : BladeFocusTarget()
    data object ToggleCompanion : BladeFocusTarget()
    data object MediaPlayPause : BladeFocusTarget()
    data object UnlockNotifications : BladeFocusTarget()
    data object ClearNotifications : BladeFocusTarget()
    data class NotificationItem(val key: String) : BladeFocusTarget()
}

private sealed class BladeNavRow {
    data class Single(val target: BladeFocusTarget) : BladeNavRow()
    data class Pair(val left: BladeFocusTarget, val right: BladeFocusTarget) : BladeNavRow()

    fun targetAt(col: Int): BladeFocusTarget = when (this) {
        is Single -> target
        is Pair -> if (col <= 0) left else right
    }
}

/**
 * Floating Obsidian Right-Side Quick Settings Blade Overlay on the primary screen:
 * - Touch-mode-only slim right-edge pull handle + swipe-in gesture (hidden in controller mode)
 * - Compact interactive capsule fill sliders for Brightness (synced or split Top/Bottom) & Volume
 * - True 2D grid controller navigation across sliders, 2-column quick toggles, media, and alerts
 * - Single-line header with live clock, date, color-coded battery pill, and active Bluetooth chip
 * - Context-aware controller keycap footer visible only in controller mode
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickSettingsBladeOverlay(
    isOpen: Boolean,
    inputMode: ShellInputMode,
    permissionState: SystemPermissionState,
    deviceQuickStatus: DeviceQuickStatus,
    batteryPercent: Int,
    isDualScreenActive: Boolean,
    swapScreensActive: Boolean,
    isSecondaryManuallySleeping: Boolean,
    autoGamingDndActive: Boolean = false,
    gameCompanionActive: Boolean = false,
    mediaState: CompanionMediaState,
    recentNotifications: List<CompanionNotificationItem>,
    showMediaAndTicker: Boolean,
    hasUnreadNotifications: Boolean,
    notificationEdgePulseTick: Int,
    hapticsEnabled: Boolean,
    bladeNavEvents: SharedFlow<GridNavEvent>,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onBrightnessChanged: (Int) -> Unit,
    onStepBrightness: (Int) -> Unit,
    onVolumePercentChanged: (Int) -> Unit,
    onStepVolume: (Int) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSwapScreens: () -> Unit,
    onToggleSleepSecondScreen: () -> Unit,
    onBluetoothAction: () -> Unit,
    onWifiAction: () -> Unit,
    onToggleAutoGamingDnd: () -> Unit = {},
    onToggleGameCompanion: () -> Unit = {},
    onRequestBrightnessPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    isBatteryCharging: Boolean = false,
    uiSoundsEnabled: Boolean = true,
    telemetry: HardwareTelemetrySnapshot = HardwareTelemetrySnapshot(),
    buttonLayout: FaceButtonLayout = FaceButtonLayout.NINTENDO,
    isBrightnessSplitEnabled: Boolean = false,
    topScreenBrightness: Int = 180,
    bottomScreenBrightness: Int = 180,
    onToggleBrightnessSplit: () -> Unit = {},
    onTopBrightnessChanged: (Int) -> Unit = {},
    onBottomBrightnessChanged: (Int) -> Unit = {},
    onStepTopBrightness: (Int) -> Unit = {},
    onStepBottomBrightness: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val isControllerMode = inputMode == ShellInputMode.CONTROLLER
    val effectiveBrightnessSplit = isDualScreenActive && isBrightnessSplitEnabled

    // Live clock & date ticking every 15s while open
    var clockLabel by remember { mutableStateOf(formatCurrentClock()) }
    var dateLabel by remember { mutableStateOf(formatCurrentDate()) }
    LaunchedEffect(isOpen) {
        if (isOpen) {
            while (true) {
                clockLabel = formatCurrentClock()
                dateLabel = formatCurrentDate()
                delay(15_000L)
            }
        }
    }

    val osAccent = LocalKoreOsTheme.current.accent
    // Dynamic 2D navigation rows reflecting visible controls
    val navRows = remember(
        isDualScreenActive,
        effectiveBrightnessSplit,
        showMediaAndTicker,
        mediaState.isActive,
        permissionState.hasNotificationListenerAccess,
        recentNotifications
    ) {
        buildList {
            if (effectiveBrightnessSplit) {
                add(BladeNavRow.Single(BladeFocusTarget.TopBrightness))
                add(BladeNavRow.Single(BladeFocusTarget.BottomBrightness))
            } else {
                add(BladeNavRow.Single(BladeFocusTarget.Brightness))
            }
            add(BladeNavRow.Single(BladeFocusTarget.Volume))
            if (isDualScreenActive) {
                add(BladeNavRow.Pair(BladeFocusTarget.ToggleSwap, BladeFocusTarget.ToggleSleep))
            }
            add(BladeNavRow.Pair(BladeFocusTarget.ToggleBluetooth, BladeFocusTarget.ToggleWifi))
            add(BladeNavRow.Pair(BladeFocusTarget.ToggleDnd, BladeFocusTarget.ToggleCompanion))
            if (showMediaAndTicker && mediaState.isActive) {
                add(BladeNavRow.Single(BladeFocusTarget.MediaPlayPause))
            }
            if (showMediaAndTicker && !permissionState.hasNotificationListenerAccess) {
                add(BladeNavRow.Single(BladeFocusTarget.UnlockNotifications))
            }
            if (showMediaAndTicker && recentNotifications.isNotEmpty()) {
                add(BladeNavRow.Single(BladeFocusTarget.ClearNotifications))
                recentNotifications.forEach { item ->
                    add(BladeNavRow.Single(BladeFocusTarget.NotificationItem(item.key)))
                }
            }
        }
    }

    var focusedRowIndex by remember(isOpen) { mutableIntStateOf(0) }
    var preferredCol by remember(isOpen) { mutableIntStateOf(0) }
    var didInitialMount by remember(isOpen) { mutableStateOf(false) }

    LaunchedEffect(isOpen) {
        if (isOpen) {
            didInitialMount = false
            // Flip on next frame/coroutine turn so initial mount never auto-scrolls away from header
            delay(16L)
            didInitialMount = true
        }
    }

    LaunchedEffect(navRows.size) {
        if (navRows.isNotEmpty() && focusedRowIndex > navRows.lastIndex) {
            focusedRowIndex = navRows.lastIndex
        }
    }

    val safeRowIndex = focusedRowIndex.coerceIn(0, (navRows.size - 1).coerceAtLeast(0))
    val activeRow = navRows.getOrNull(safeRowIndex)
    val activeTarget = activeRow?.targetAt(preferredCol)

    val currentNavRows by rememberUpdatedState(navRows)
    val currentCanWriteSettings by rememberUpdatedState(permissionState.canWriteSystemSettings)
    val currentIsDualScreenActive by rememberUpdatedState(isDualScreenActive)
    val currentHasBluetoothConnect by rememberUpdatedState(permissionState.hasBluetoothConnect)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentSounds by rememberUpdatedState(uiSoundsEnabled)
    val currentOnStepBrightness by rememberUpdatedState(onStepBrightness)
    val currentOnStepTopBrightness by rememberUpdatedState(onStepTopBrightness)
    val currentOnStepBottomBrightness by rememberUpdatedState(onStepBottomBrightness)
    val currentOnToggleBrightnessSplit by rememberUpdatedState(onToggleBrightnessSplit)
    val currentOnStepVolume by rememberUpdatedState(onStepVolume)
    val currentOnToggleMute by rememberUpdatedState(onToggleMute)
    val currentOnToggleSwap by rememberUpdatedState(onToggleSwapScreens)
    val currentOnToggleSleep by rememberUpdatedState(onToggleSleepSecondScreen)
    val currentOnBluetoothAction by rememberUpdatedState(onBluetoothAction)
    val currentOnRequestBtPerm by rememberUpdatedState(onRequestBluetoothPermission)
    val currentOnWifiAction by rememberUpdatedState(onWifiAction)
    val currentOnToggleDnd by rememberUpdatedState(onToggleAutoGamingDnd)
    val currentOnToggleCompanion by rememberUpdatedState(onToggleGameCompanion)
    val currentOnReqBrightness by rememberUpdatedState(onRequestBrightnessPermission)
    val currentOnReqNotifAccess by rememberUpdatedState(onRequestNotificationAccess)
    val currentOnMediaPrev by rememberUpdatedState(onMediaPrev)
    val currentOnMediaPlayPause by rememberUpdatedState(onMediaPlayPause)
    val currentOnMediaNext by rememberUpdatedState(onMediaNext)
    val currentOnDismissNotif by rememberUpdatedState(onDismissNotification)
    val currentOnClearAllNotifs by rememberUpdatedState(onClearAllNotifications)

    fun feedbackTick() {
        HapticHelper.performFocusTick(context, currentHaptics)
        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, currentSounds)
    }

    fun feedbackBoundary() {
        HapticHelper.performBoundaryThud(context, currentHaptics)
        UiSoundEngine.play(UiSoundEffect.BOUNDARY, currentSounds)
    }

    fun feedbackConfirm() {
        HapticHelper.performConfirmClick(context, currentHaptics)
        UiSoundEngine.play(UiSoundEffect.CONFIRM, currentSounds)
    }

    val handleBluetoothClick: () -> Unit = {
        if (!currentHasBluetoothConnect) {
            currentOnRequestBtPerm()
        } else {
            currentOnBluetoothAction()
        }
    }

    val syncFocusTo: (BladeFocusTarget) -> Unit = { target ->
        val idx = navRows.indexOfFirst { row ->
            when (row) {
                is BladeNavRow.Single -> row.target == target
                is BladeNavRow.Pair -> row.left == target || row.right == target
            }
        }
        if (idx >= 0) {
            focusedRowIndex = idx
            val row = navRows[idx]
            if (row is BladeNavRow.Pair) {
                preferredCol = if (row.right == target) 1 else 0
            }
        }
    }

    LaunchedEffect(isOpen, bladeNavEvents) {
        if (!isOpen) return@LaunchedEffect
        bladeNavEvents.collect { event ->
            val rows = currentNavRows
            if (rows.isEmpty()) return@collect
            val curIdx = focusedRowIndex.coerceIn(0, rows.lastIndex)
            val row = rows[curIdx]
            val target = row.targetAt(preferredCol)

            when (event) {
                GridNavEvent.MOVE_UP -> {
                    if (curIdx > 0) {
                        focusedRowIndex = curIdx - 1
                        feedbackTick()
                    } else {
                        feedbackBoundary()
                    }
                }

                GridNavEvent.MOVE_DOWN -> {
                    if (curIdx < rows.lastIndex) {
                        focusedRowIndex = curIdx + 1
                        feedbackTick()
                    } else {
                        feedbackBoundary()
                    }
                }

                GridNavEvent.PAGE_UP -> {
                    if (curIdx > 0) {
                        focusedRowIndex = 0
                        feedbackTick()
                    } else {
                        feedbackBoundary()
                    }
                }

                GridNavEvent.PAGE_DOWN -> {
                    if (curIdx < rows.lastIndex) {
                        focusedRowIndex = rows.lastIndex
                        feedbackTick()
                    } else {
                        feedbackBoundary()
                    }
                }

                GridNavEvent.MOVE_LEFT -> {
                    when {
                        target == BladeFocusTarget.Brightness -> {
                            if (currentCanWriteSettings) {
                                currentOnStepBrightness(-5)
                                feedbackTick()
                            } else {
                                feedbackBoundary()
                            }
                        }
                        target == BladeFocusTarget.TopBrightness -> {
                            currentOnStepTopBrightness(-5)
                            feedbackTick()
                        }
                        target == BladeFocusTarget.BottomBrightness -> {
                            currentOnStepBottomBrightness(-5)
                            feedbackTick()
                        }
                        target == BladeFocusTarget.Volume -> {
                            currentOnStepVolume(-5)
                            feedbackTick()
                        }
                        row is BladeNavRow.Pair -> {
                            if (preferredCol != 0) {
                                preferredCol = 0
                                feedbackTick()
                            } else {
                                feedbackBoundary()
                            }
                        }
                        target == BladeFocusTarget.MediaPlayPause -> {
                            currentOnMediaPrev()
                            feedbackTick()
                        }
                        else -> feedbackBoundary()
                    }
                }

                GridNavEvent.MOVE_RIGHT -> {
                    when {
                        target == BladeFocusTarget.Brightness -> {
                            if (currentCanWriteSettings) {
                                currentOnStepBrightness(5)
                                feedbackTick()
                            } else {
                                feedbackBoundary()
                            }
                        }
                        target == BladeFocusTarget.TopBrightness -> {
                            currentOnStepTopBrightness(5)
                            feedbackTick()
                        }
                        target == BladeFocusTarget.BottomBrightness -> {
                            currentOnStepBottomBrightness(5)
                            feedbackTick()
                        }
                        target == BladeFocusTarget.Volume -> {
                            currentOnStepVolume(5)
                            feedbackTick()
                        }
                        row is BladeNavRow.Pair -> {
                            if (preferredCol != 1) {
                                preferredCol = 1
                                feedbackTick()
                            } else {
                                feedbackBoundary()
                            }
                        }
                        target == BladeFocusTarget.MediaPlayPause -> {
                            currentOnMediaNext()
                            feedbackTick()
                        }
                        else -> feedbackBoundary()
                    }
                }

                GridNavEvent.CONFIRM -> {
                    feedbackConfirm()
                    when (target) {
                        BladeFocusTarget.Brightness -> {
                            if (!currentCanWriteSettings) {
                                currentOnReqBrightness()
                            } else if (currentIsDualScreenActive) {
                                currentOnToggleBrightnessSplit()
                            }
                        }
                        BladeFocusTarget.TopBrightness,
                        BladeFocusTarget.BottomBrightness -> currentOnToggleBrightnessSplit()
                        BladeFocusTarget.Volume -> currentOnToggleMute()
                        BladeFocusTarget.ToggleSwap -> currentOnToggleSwap()
                        BladeFocusTarget.ToggleSleep -> currentOnToggleSleep()
                        BladeFocusTarget.ToggleBluetooth -> handleBluetoothClick()
                        BladeFocusTarget.ToggleWifi -> currentOnWifiAction()
                        BladeFocusTarget.ToggleDnd -> currentOnToggleDnd()
                        BladeFocusTarget.ToggleCompanion -> currentOnToggleCompanion()
                        BladeFocusTarget.MediaPlayPause -> currentOnMediaPlayPause()
                        BladeFocusTarget.UnlockNotifications -> currentOnReqNotifAccess()
                        BladeFocusTarget.ClearNotifications -> currentOnClearAllNotifs()
                        is BladeFocusTarget.NotificationItem -> currentOnDismissNotif(target.key)
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bladeWidth = (maxWidth - 28.dp).coerceIn(280.dp, 336.dp)

        // 1. Razor-thin Right-Edge Notification Light (visible when closed)
        if (!isOpen && showMediaAndTicker) {
            RightEdgeNotificationLight(
                hasUnreadNotifications = hasUnreadNotifications,
                notificationEdgePulseTick = notificationEdgePulseTick
            )
        }

        // 2. Touch-Mode-Only Slim Right-Edge Pull Handle & Swipe-In Detector
        if (!isOpen && inputMode == ShellInputMode.TOUCH) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(24.dp)
                    .fillMaxHeight(0.42f)
                    .pointerInput(Unit) {
                        var accumulatedDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { accumulatedDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                accumulatedDrag += dragAmount
                                if (accumulatedDrag < -36f) {
                                    accumulatedDrag = 0f
                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                    onOpen()
                                }
                            }
                        )
                    }
                    .testTag("quick_blade_edge_swipe_zone"),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                onOpen()
                            }
                        )
                        .testTag("quick_blade_touch_handle"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(46.dp)
                            .clip(RoundedCornerShape(topStart = 99.dp, bottomStart = 99.dp))
                            .background(
                                if (hasUnreadNotifications) {
                                    osAccent.copy(alpha = 0.88f)
                                } else {
                                    Color.White.copy(alpha = 0.30f)
                                }
                            )
                    )
                }
            }
        }

        // 3. Soft Dimmed Backdrop Scrim
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AmoledBlack.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
                    .testTag("quick_blade_backdrop")
            )
        }

        // 4. Flush Right-Edge Docked Obsidian Glass Quick Settings Blade
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
        ) {
            val bladeShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
            Surface(
                shape = bladeShape,
                color = Color.Transparent,
                border = null,
                modifier = Modifier
                    .width(bladeWidth)
                    .fillMaxHeight()
                    .clip(bladeShape)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF141B2B).copy(alpha = 0.96f),
                                Color(0xFF070A12).copy(alpha = 0.98f)
                            )
                        )
                    )
                    .drawWithContent {
                        // Subtle page-accent radial ambient glow behind header
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    osAccent.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.35f, 0f),
                                radius = size.width * 0.95f
                            ),
                            radius = size.width * 0.95f,
                            center = Offset(size.width * 0.35f, 0f)
                        )

                        drawContent()

                        // Inward translucent accent bloom ONLY along the left sliding edge
                        val bloomW = 14.dp.toPx()
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    osAccent.copy(alpha = 0.24f),
                                    Color.Transparent
                                ),
                                startX = 0f,
                                endX = bloomW
                            ),
                            topLeft = Offset.Zero,
                            size = Size(bloomW, size.height)
                        )
                        // Delicate top-edge specular acrylic catch-light rim
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.32f),
                                    Color.White.copy(alpha = 0.12f),
                                    Color.Transparent
                                ),
                                startX = 0f,
                                endX = size.width
                            ),
                            topLeft = Offset.Zero,
                            size = Size(size.width, 1.dp.toPx())
                        )
                        // Crisp vertical luminous highlight strictly on the left sliding edge
                        val edgeW = 1.5.dp.toPx()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    osAccent.copy(alpha = 0.95f),
                                    osAccent.copy(alpha = 0.36f)
                                ),
                                startY = 0f,
                                endY = size.height
                            ),
                            topLeft = Offset.Zero,
                            size = Size(edgeW, size.height)
                        )
                    }
                    .pointerInput(Unit) {
                        var rightDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { rightDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                rightDrag += dragAmount
                                if (rightDrag > 54f) {
                                    rightDrag = 0f
                                    onClose()
                                }
                            }
                        )
                    }
                    .testTag("quick_settings_blade")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Single-Line Modern Header: Clock + Date | Bare Status Icons + Close
                    val btDevice = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
                    val batteryAccent = when {
                        isBatteryCharging || batteryPercent > 25 -> CloudEmerald
                        batteryPercent in 16..25 -> HardcoreGold
                        else -> AlertCrimson
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            Text(
                                text = clockLabel,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                modifier = Modifier.testTag("quick_blade_clock")
                            )
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (btDevice != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.widthIn(max = 82.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bluetooth,
                                        contentDescription = null,
                                        tint = osAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = btDevice.batteryPercent?.let { "$it%" } ?: btDevice.name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = osAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Bare Percentage-Fill Battery Icon + % (no pill)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                KorePercentageBatteryIcon(
                                    percent = batteryPercent,
                                    isCharging = isBatteryCharging,
                                    tint = batteryAccent,
                                    width = 22.dp,
                                    height = 12.dp
                                )
                                Text(
                                    text = "$batteryPercent%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = batteryAccent,
                                    maxLines = 1
                                )
                            }

                            // Circular Close Button
                            Surface(
                                onClick = onClose,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("quick_blade_close_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close Quick Settings",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Compact Live Hardware Vitals Strip
                    BladeLiveVitalsStrip(
                        telemetry = telemetry,
                        accent = osAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_blade_vitals_strip")
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))

                    // Scrollable Control Stack
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Brightness Capsule Fill Slider(s): synced by default, Split/Sync toggle in dual-screen mode
                        if (effectiveBrightnessSplit) {
                            val clampedTop = topScreenBrightness.coerceIn(10, 255)
                            val topPct = ((clampedTop / 255f) * 100f).roundToInt().coerceIn(4, 100)
                            val isTopFocused = activeTarget == BladeFocusTarget.TopBrightness
                            val topRequester = remember { BringIntoViewRequester() }
                            LaunchedEffect(isTopFocused, didInitialMount) {
                                if (isTopFocused && didInitialMount) {
                                    runCatching { topRequester.bringIntoView() }
                                }
                            }
                            BladeCapsuleSlider(
                                title = "Top Screen",
                                valueText = "$topPct%",
                                progressFraction = ((clampedTop - 10f) / (255f - 10f)).coerceIn(0f, 1f),
                                icon = Icons.Default.Brightness6,
                                accent = HardcoreGold,
                                enabled = true,
                                isDimmed = false,
                                isFocused = isTopFocused,
                                showFocusRing = isControllerMode && isTopFocused,
                                actionBadgeText = "Sync",
                                actionBadgeTag = "quick_blade_brightness_split_toggle",
                                actionBadgeAccent = osAccent,
                                onActionBadgeClick = onToggleBrightnessSplit,
                                onFractionChange = { frac ->
                                    syncFocusTo(BladeFocusTarget.TopBrightness)
                                    val next = (10f + frac * (255f - 10f)).roundToInt().coerceIn(10, 255)
                                    onTopBrightnessChanged(next)
                                },
                                modifier = Modifier
                                    .bringIntoViewRequester(topRequester)
                                    .semantics { this[BladeItemFocusedKey] = isTopFocused }
                                    .testTag("quick_blade_top_brightness_slider")
                            )

                            val clampedBottom = bottomScreenBrightness.coerceIn(10, 255)
                            val bottomPct = ((clampedBottom / 255f) * 100f).roundToInt().coerceIn(4, 100)
                            val isBottomFocused = activeTarget == BladeFocusTarget.BottomBrightness
                            val bottomRequester = remember { BringIntoViewRequester() }
                            LaunchedEffect(isBottomFocused, didInitialMount) {
                                if (isBottomFocused && didInitialMount) {
                                    runCatching { bottomRequester.bringIntoView() }
                                }
                            }
                            BladeCapsuleSlider(
                                title = "Bottom Screen",
                                valueText = "$bottomPct%",
                                progressFraction = ((clampedBottom - 10f) / (255f - 10f)).coerceIn(0f, 1f),
                                icon = Icons.Default.Brightness6,
                                accent = SoftcoreSky,
                                enabled = true,
                                isDimmed = false,
                                isFocused = isBottomFocused,
                                showFocusRing = isControllerMode && isBottomFocused,
                                onFractionChange = { frac ->
                                    syncFocusTo(BladeFocusTarget.BottomBrightness)
                                    val next = (10f + frac * (255f - 10f)).roundToInt().coerceIn(10, 255)
                                    onBottomBrightnessChanged(next)
                                },
                                modifier = Modifier
                                    .bringIntoViewRequester(bottomRequester)
                                    .semantics { this[BladeItemFocusedKey] = isBottomFocused }
                                    .testTag("quick_blade_bottom_brightness_slider")
                            )
                        } else {
                            val brightnessLevel = deviceQuickStatus.brightnessLevel.coerceIn(10, 255)
                            val brightnessPct = ((brightnessLevel / 255f) * 100f).roundToInt().coerceIn(4, 100)
                            val isBrightnessFocused = activeTarget == BladeFocusTarget.Brightness
                            val brightnessRequester = remember { BringIntoViewRequester() }
                            LaunchedEffect(isBrightnessFocused, didInitialMount) {
                                if (isBrightnessFocused && didInitialMount) {
                                    runCatching { brightnessRequester.bringIntoView() }
                                }
                            }
                            BladeCapsuleSlider(
                                title = "Brightness",
                                valueText = "$brightnessPct%",
                                progressFraction = ((brightnessLevel - 10f) / (255f - 10f)).coerceIn(0f, 1f),
                                icon = Icons.Default.Brightness6,
                                accent = HardcoreGold,
                                enabled = permissionState.canWriteSystemSettings,
                                isDimmed = !permissionState.canWriteSystemSettings,
                                isFocused = isBrightnessFocused,
                                showFocusRing = isControllerMode && isBrightnessFocused,
                                unlockBadgeText = if (!permissionState.canWriteSystemSettings) "Unlock" else null,
                                unlockBadgeTag = "quick_blade_unlock_brightness",
                                onUnlockClick = onRequestBrightnessPermission,
                                actionBadgeText = if (isDualScreenActive) "Split" else null,
                                actionBadgeTag = "quick_blade_brightness_split_toggle",
                                actionBadgeAccent = osAccent,
                                onActionBadgeClick = if (isDualScreenActive) onToggleBrightnessSplit else null,
                                onFractionChange = { frac ->
                                    syncFocusTo(BladeFocusTarget.Brightness)
                                    val next = (10f + frac * (255f - 10f)).roundToInt().coerceIn(10, 255)
                                    onBrightnessChanged(next)
                                },
                                onIconClick = if (!permissionState.canWriteSystemSettings) onRequestBrightnessPermission else null,
                                iconContentDescription = if (!permissionState.canWriteSystemSettings) "Unlock Brightness Control" else null,
                                modifier = Modifier
                                    .bringIntoViewRequester(brightnessRequester)
                                    .semantics { this[BladeItemFocusedKey] = isBrightnessFocused }
                                    .testTag("quick_blade_brightness_slider")
                            )
                        }

                        // Media Volume Capsule Fill Slider (with quick Mute on icon tap / Confirm)
                        val isVolumeFocused = activeTarget == BladeFocusTarget.Volume
                        val volumeRequester = remember { BringIntoViewRequester() }
                        LaunchedEffect(isVolumeFocused, didInitialMount) {
                            if (isVolumeFocused && didInitialMount) {
                                runCatching { volumeRequester.bringIntoView() }
                            }
                        }
                        BladeCapsuleSlider(
                            title = if (deviceQuickStatus.isMediaMuted) "Volume (Muted)" else "Volume",
                            valueText = if (deviceQuickStatus.isMediaMuted) "MUTED" else "${deviceQuickStatus.mediaVolumePercent}%",
                            progressFraction = if (deviceQuickStatus.isMediaMuted) {
                                0f
                            } else {
                                (deviceQuickStatus.mediaVolumePercent / 100f).coerceIn(0f, 1f)
                            },
                            icon = if (deviceQuickStatus.isMediaMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            accent = osAccent,
                            enabled = true,
                            isDimmed = deviceQuickStatus.isMediaMuted,
                            isFocused = isVolumeFocused,
                            showFocusRing = isControllerMode && isVolumeFocused,
                            onFractionChange = { frac ->
                                syncFocusTo(BladeFocusTarget.Volume)
                                onVolumePercentChanged((frac * 100f).roundToInt().coerceIn(0, 100))
                            },
                            onIconClick = {
                                syncFocusTo(BladeFocusTarget.Volume)
                                onToggleMute()
                            },
                            iconContentDescription = if (deviceQuickStatus.isMediaMuted) "Unmute Media" else "Mute Media",
                            modifier = Modifier
                                .bringIntoViewRequester(volumeRequester)
                                .semantics { this[BladeItemFocusedKey] = isVolumeFocused }
                                .testTag("quick_blade_volume_slider")
                        )

                        // Section Label: Quick Controls
                        BladeSectionLabel(title = "QUICK CONTROLS")

                        // 2-Column Tactile Quick-Toggle Grid
                        if (isDualScreenActive) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val swapFocused = activeTarget == BladeFocusTarget.ToggleSwap
                                val swapReq = remember { BringIntoViewRequester() }
                                LaunchedEffect(swapFocused, didInitialMount) {
                                    if (swapFocused && didInitialMount) runCatching { swapReq.bringIntoView() }
                                }
                                BladeQuickToggleTile(
                                    label = "Swap Screens",
                                    subtitle = if (swapScreensActive) "Swapped" else "Standard",
                                    icon = Icons.Default.SwapHoriz,
                                    accent = osAccent,
                                    isActive = swapScreensActive,
                                    isFocused = swapFocused,
                                    showFocusRing = isControllerMode && swapFocused,
                                    onClick = {
                                        syncFocusTo(BladeFocusTarget.ToggleSwap)
                                        onToggleSwapScreens()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .bringIntoViewRequester(swapReq)
                                        .semantics { this[BladeItemFocusedKey] = swapFocused }
                                        .testTag("quick_blade_toggle_swap")
                                )

                                val sleepFocused = activeTarget == BladeFocusTarget.ToggleSleep
                                val sleepReq = remember { BringIntoViewRequester() }
                                LaunchedEffect(sleepFocused, didInitialMount) {
                                    if (sleepFocused && didInitialMount) runCatching { sleepReq.bringIntoView() }
                                }
                                BladeQuickToggleTile(
                                    label = if (isSecondaryManuallySleeping) "Wake 2nd" else "Sleep 2nd",
                                    subtitle = if (isSecondaryManuallySleeping) "Sleeping" else "Awake",
                                    icon = if (isSecondaryManuallySleeping) Icons.Default.Visibility else Icons.Default.Bedtime,
                                    accent = SoftcoreSky,
                                    isActive = isSecondaryManuallySleeping,
                                    isFocused = sleepFocused,
                                    showFocusRing = isControllerMode && sleepFocused,
                                    onClick = {
                                        syncFocusTo(BladeFocusTarget.ToggleSleep)
                                        onToggleSleepSecondScreen()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .bringIntoViewRequester(sleepReq)
                                        .semantics { this[BladeItemFocusedKey] = sleepFocused }
                                        .testTag("quick_blade_toggle_sleep")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val btFocused = activeTarget == BladeFocusTarget.ToggleBluetooth
                            val btReq = remember { BringIntoViewRequester() }
                            LaunchedEffect(btFocused, didInitialMount) {
                                if (btFocused && didInitialMount) runCatching { btReq.bringIntoView() }
                            }
                            val btSubtitle = when {
                                !permissionState.hasBluetoothConnect -> "Grant"
                                btDevice != null -> btDevice.batteryPercent?.let { "${btDevice.name} ($it%)" } ?: btDevice.name
                                else -> "Settings"
                            }
                            BladeQuickToggleTile(
                                label = "Bluetooth",
                                subtitle = btSubtitle,
                                icon = Icons.Default.Bluetooth,
                                accent = osAccent,
                                isActive = btDevice != null,
                                isFocused = btFocused,
                                showFocusRing = isControllerMode && btFocused,
                                onClick = {
                                    syncFocusTo(BladeFocusTarget.ToggleBluetooth)
                                    handleBluetoothClick()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .bringIntoViewRequester(btReq)
                                    .semantics { this[BladeItemFocusedKey] = btFocused }
                                    .testTag("quick_blade_toggle_bluetooth")
                            )

                            val wifiFocused = activeTarget == BladeFocusTarget.ToggleWifi
                            val wifiReq = remember { BringIntoViewRequester() }
                            LaunchedEffect(wifiFocused, didInitialMount) {
                                if (wifiFocused && didInitialMount) runCatching { wifiReq.bringIntoView() }
                            }
                            BladeQuickToggleTile(
                                label = "Wi-Fi",
                                subtitle = "Network",
                                icon = Icons.Default.Wifi,
                                accent = CloudEmerald,
                                isActive = false,
                                isFocused = wifiFocused,
                                showFocusRing = isControllerMode && wifiFocused,
                                onClick = {
                                    syncFocusTo(BladeFocusTarget.ToggleWifi)
                                    onWifiAction()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .bringIntoViewRequester(wifiReq)
                                    .semantics { this[BladeItemFocusedKey] = wifiFocused }
                                    .testTag("quick_blade_toggle_wifi")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val dndFocused = activeTarget == BladeFocusTarget.ToggleDnd
                            val dndReq = remember { BringIntoViewRequester() }
                            LaunchedEffect(dndFocused, didInitialMount) {
                                if (dndFocused && didInitialMount) runCatching { dndReq.bringIntoView() }
                            }
                            BladeQuickToggleTile(
                                label = "Gaming DND",
                                subtitle = if (autoGamingDndActive) "Active" else "Off",
                                icon = Icons.Default.DoNotDisturbOn,
                                accent = HardcoreGold,
                                isActive = autoGamingDndActive,
                                isFocused = dndFocused,
                                showFocusRing = isControllerMode && dndFocused,
                                onClick = {
                                    syncFocusTo(BladeFocusTarget.ToggleDnd)
                                    onToggleAutoGamingDnd()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .bringIntoViewRequester(dndReq)
                                    .semantics { this[BladeItemFocusedKey] = dndFocused }
                                    .testTag("quick_blade_toggle_dnd")
                            )

                            val compFocused = activeTarget == BladeFocusTarget.ToggleCompanion
                            val compReq = remember { BringIntoViewRequester() }
                            LaunchedEffect(compFocused, didInitialMount) {
                                if (compFocused && didInitialMount) runCatching { compReq.bringIntoView() }
                            }
                            BladeQuickToggleTile(
                                label = "Companion",
                                subtitle = if (gameCompanionActive) "Active" else "Off",
                                icon = Icons.Default.DashboardCustomize,
                                accent = osAccent,
                                isActive = gameCompanionActive,
                                isFocused = compFocused,
                                showFocusRing = isControllerMode && compFocused,
                                onClick = {
                                    syncFocusTo(BladeFocusTarget.ToggleCompanion)
                                    onToggleGameCompanion()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .bringIntoViewRequester(compReq)
                                    .semantics { this[BladeItemFocusedKey] = compFocused }
                                    .testTag("quick_blade_toggle_companion")
                            )
                        }

                        // Compact Now Playing & Streamlined Alerts Section
                        if (showMediaAndTicker) {
                            Spacer(modifier = Modifier.height(2.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.07f))

                            if (mediaState.isActive) {
                                val mediaFocused = activeTarget == BladeFocusTarget.MediaPlayPause
                                val mediaReq = remember { BringIntoViewRequester() }
                                LaunchedEffect(mediaFocused, didInitialMount) {
                                    if (mediaFocused && didInitialMount) runCatching { mediaReq.bringIntoView() }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isControllerMode && mediaFocused) {
                                        osAccent.copy(alpha = 0.14f)
                                    } else {
                                        Color.White.copy(alpha = 0.045f)
                                    },
                                    border = BorderStroke(
                                        width = if (isControllerMode && mediaFocused) 1.5.dp else 1.dp,
                                        color = if (isControllerMode && mediaFocused) {
                                            osAccent
                                        } else {
                                            Color.White.copy(alpha = 0.09f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(mediaReq)
                                        .semantics { this[BladeItemFocusedKey] = mediaFocused }
                                        .testTag("quick_blade_now_playing")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .background(
                                                    color = osAccent.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(10.dp)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = osAccent,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mediaState.title.ifBlank { "Now Playing" },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (mediaState.artist.isNotBlank()) {
                                                Text(
                                                    text = mediaState.artist,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (isControllerMode && mediaFocused) {
                                                Text(
                                                    text = "‹",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = osAccent.copy(alpha = 0.8f)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    syncFocusTo(BladeFocusTarget.MediaPlayPause)
                                                    onMediaPrev()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.SkipPrevious,
                                                    contentDescription = "Previous track",
                                                    tint = TextPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Surface(
                                                onClick = {
                                                    syncFocusTo(BladeFocusTarget.MediaPlayPause)
                                                    onMediaPlayPause()
                                                },
                                                shape = CircleShape,
                                                color = osAccent,
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                        contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                                                        tint = ObsidianDeck,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    syncFocusTo(BladeFocusTarget.MediaPlayPause)
                                                    onMediaNext()
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.SkipNext,
                                                    contentDescription = "Next track",
                                                    tint = TextPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (isControllerMode && mediaFocused) {
                                                Text(
                                                    text = "›",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = osAccent.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Alerts Header + Count Pill + Focusable Clear All Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = SoftcoreSky,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "ALERTS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.9.sp
                                        ),
                                        color = TextSecondary
                                    )
                                    if (recentNotifications.isNotEmpty()) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = SoftcoreSky.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = recentNotifications.size.toString(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = SoftcoreSky,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                if (recentNotifications.isNotEmpty()) {
                                    val clearFocused = activeTarget == BladeFocusTarget.ClearNotifications
                                    val clearReq = remember { BringIntoViewRequester() }
                                    LaunchedEffect(clearFocused, didInitialMount) {
                                        if (clearFocused && didInitialMount) runCatching { clearReq.bringIntoView() }
                                    }
                                    Surface(
                                        onClick = {
                                            syncFocusTo(BladeFocusTarget.ClearNotifications)
                                            onClearAllNotifications()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isControllerMode && clearFocused) {
                                            osAccent.copy(alpha = 0.22f)
                                        } else {
                                            Color.White.copy(alpha = 0.06f)
                                        },
                                        border = BorderStroke(
                                            width = if (isControllerMode && clearFocused) 1.5.dp else 1.dp,
                                            color = if (isControllerMode && clearFocused) osAccent else Color.White.copy(alpha = 0.10f)
                                        ),
                                        modifier = Modifier
                                            .bringIntoViewRequester(clearReq)
                                            .semantics { this[BladeItemFocusedKey] = clearFocused }
                                            .testTag("quick_blade_clear_notifications")
                                    ) {
                                        Text(
                                            text = "Clear All",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isControllerMode && clearFocused) TextPrimary else osAccent,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Inline Notification Access Unlock Card (only when missing permission)
                            if (!permissionState.hasNotificationListenerAccess) {
                                val unlockFocused = activeTarget == BladeFocusTarget.UnlockNotifications
                                val unlockReq = remember { BringIntoViewRequester() }
                                LaunchedEffect(unlockFocused, didInitialMount) {
                                    if (unlockFocused && didInitialMount) runCatching { unlockReq.bringIntoView() }
                                }
                                Surface(
                                    onClick = {
                                        syncFocusTo(BladeFocusTarget.UnlockNotifications)
                                        onRequestNotificationAccess()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isControllerMode && unlockFocused) {
                                        HardcoreGold.copy(alpha = 0.22f)
                                    } else {
                                        HardcoreGold.copy(alpha = 0.10f)
                                    },
                                    border = BorderStroke(
                                        width = if (isControllerMode && unlockFocused) 1.5.dp else 1.dp,
                                        color = if (isControllerMode && unlockFocused) {
                                            HardcoreGold
                                        } else {
                                            HardcoreGold.copy(alpha = 0.38f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(unlockReq)
                                        .semantics { this[BladeItemFocusedKey] = unlockFocused }
                                        .testTag("quick_blade_unlock_notifications")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LockOpen,
                                            contentDescription = null,
                                            tint = HardcoreGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Enable Alerts & Media",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = HardcoreGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Grant",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                    }
                                }
                            } else if (recentNotifications.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = CloudEmerald.copy(alpha = 0.72f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "All caught up",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                            }

                            if (recentNotifications.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    recentNotifications.forEach { item ->
                                        val notifTarget = BladeFocusTarget.NotificationItem(item.key)
                                        val isNotifFocused = activeTarget == notifTarget
                                        val notifReq = remember(item.key) { BringIntoViewRequester() }
                                        LaunchedEffect(isNotifFocused, didInitialMount) {
                                            if (isNotifFocused && didInitialMount) {
                                                runCatching { notifReq.bringIntoView() }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isControllerMode && isNotifFocused) {
                                                SoftcoreSky.copy(alpha = 0.14f)
                                            } else {
                                                Color.White.copy(alpha = 0.045f)
                                            },
                                            border = BorderStroke(
                                                width = if (isControllerMode && isNotifFocused) 1.5.dp else 1.dp,
                                                color = if (isControllerMode && isNotifFocused) {
                                                    SoftcoreSky
                                                } else {
                                                    Color.White.copy(alpha = 0.08f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .bringIntoViewRequester(notifReq)
                                                .clickable(role = Role.Button) {
                                                    syncFocusTo(notifTarget)
                                                    onDismissNotification(item.key)
                                                }
                                                .semantics { this[BladeItemFocusedKey] = isNotifFocused }
                                                .testTag("quick_blade_notif_${item.key}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.appLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            letterSpacing = 0.3.sp
                                                        ),
                                                        color = SoftcoreSky,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = item.title,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (item.text.isNotBlank()) {
                                                        Text(
                                                            text = item.text,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = TextSecondary,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { onDismissNotification(item.key) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Dismiss notification",
                                                        tint = TextMuted,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    // Context-Aware Keycap Footer (Controller Mode Only)
                    if (isControllerMode) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        BladeControllerFooter(
                            activeTarget = activeTarget,
                            canWriteSettings = permissionState.canWriteSystemSettings,
                            isMediaMuted = deviceQuickStatus.isMediaMuted,
                            isDualScreenActive = isDualScreenActive,
                            buttonLayout = buttonLayout
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BladeLiveVitalsStrip(
    telemetry: HardwareTelemetrySnapshot,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tempVal = telemetry.effectiveTempCelsius
    val tempColor = when {
        tempVal == null -> TextMuted
        telemetry.isSocTemp && tempVal >= 80f -> AlertCrimson
        telemetry.isSocTemp && tempVal >= 68f -> HardcoreGold
        !telemetry.isSocTemp && tempVal >= 42f -> AlertCrimson
        !telemetry.isSocTemp && tempVal >= 38f -> HardcoreGold
        else -> CloudEmerald
    }
    val tempText = tempVal?.let { "${it.roundToInt()}°C" } ?: "—"
    val cpuText = telemetry.cpuMaxGhz?.let { String.format(Locale.US, "%.2fGHz", it) } ?: "—"
    val gpuText = telemetry.gpuMhz?.let { "${it}MHz" } ?: "—"
    val pwrText = telemetry.powerWatts?.let { watts ->
        if (watts > 0.05f) String.format(Locale.US, "+%.1fW", watts)
        else String.format(Locale.US, "%.1fW", watts)
    } ?: "—"

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.045f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BladeVitalChip(label = if (telemetry.isSocTemp) "SOC" else "TEMP", value = tempText, valueColor = tempColor, modifier = Modifier.weight(1f))
            BladeVitalChip(label = "CPU", value = cpuText, valueColor = accent, modifier = Modifier.weight(1f))
            BladeVitalChip(label = "GPU", value = gpuText, valueColor = SoftcoreSky, modifier = Modifier.weight(1f))
            BladeVitalChip(label = "PWR", value = pwrText, valueColor = HardcoreGold, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun BladeVitalChip(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            ),
            color = TextMuted,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BladeSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp
        ),
        color = TextMuted,
        modifier = Modifier.padding(start = 2.dp, top = 2.dp)
    )
}

@Composable
private fun BladeCapsuleSlider(
    title: String,
    valueText: String,
    progressFraction: Float,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    isDimmed: Boolean,
    isFocused: Boolean,
    showFocusRing: Boolean,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    unlockBadgeText: String? = null,
    unlockBadgeTag: String? = null,
    onUnlockClick: (() -> Unit)? = null,
    actionBadgeText: String? = null,
    actionBadgeTag: String? = null,
    actionBadgeAccent: Color? = null,
    onActionBadgeClick: (() -> Unit)? = null,
    onIconClick: (() -> Unit)? = null,
    iconContentDescription: String? = null
) {
    val animatedFraction by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "blade_capsule_fill"
    )
    var trackWidthPx by remember { mutableIntStateOf(1) }
    val currentOnFractionChange by rememberUpdatedState(onFractionChange)
    val effectiveAccent = if (isDimmed) TextMuted else accent
    val shape = RoundedCornerShape(16.dp)

    Surface(
        shape = shape,
        color = Color(0xFF0D1220).copy(alpha = 0.88f),
        border = null,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .koreConsoleFocusHalo(
                focused = showFocusRing,
                shape = shape,
                accentColor = effectiveAccent,
                borderWidth = 2.dp,
                focusedScale = 1.015f,
                restingBorderColor = if (!enabled) HardcoreGold.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.08f),
                restingBorderWidth = 1.dp,
                enableShimmer = false,
                enable3dTilt = false
            )
            .clip(shape)
            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                    currentOnFractionChange(frac)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    // Consume horizontal drag so right-scrubbing never triggers Blade swipe-to-close
                    change.consume()
                    val frac = (change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                    currentOnFractionChange(frac)
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Sleek rounded inset progress track with glowing fill & vertical thumb nub
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 2.dp.toPx()
                val trackRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.03f),
                    topLeft = Offset(inset, inset),
                    size = Size((size.width - inset * 2).coerceAtLeast(0f), (size.height - inset * 2).coerceAtLeast(0f)),
                    cornerRadius = trackRadius
                )
                val fillW = (size.width * animatedFraction).coerceIn(0f, size.width)
                if (fillW > 4f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                effectiveAccent.copy(alpha = if (isDimmed) 0.14f else 0.22f),
                                effectiveAccent.copy(alpha = if (isDimmed) 0.22f else 0.44f)
                            ),
                            startX = 0f,
                            endX = fillW
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillW, size.height),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx())
                    )
                    // Glowing vertical thumb nub at fill frontier
                    val nubW = 4.dp.toPx()
                    val nubH = size.height * 0.46f
                    val nubX = (fillW - nubW - 5.dp.toPx()).coerceIn(4.dp.toPx(), (size.width - nubW - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                    val nubY = (size.height - nubH) * 0.5f
                    drawRoundRect(
                        color = effectiveAccent.copy(alpha = 0.35f),
                        topLeft = Offset(nubX - 2.dp.toPx(), nubY - 2.dp.toPx()),
                        size = Size(nubW + 4.dp.toPx(), nubH + 4.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isDimmed) 0.55f else 0.96f),
                        topLeft = Offset(nubX, nubY),
                        size = Size(nubW, nubH),
                        cornerRadius = CornerRadius(nubW * 0.5f, nubW * 0.5f)
                    )
                }
            }

            // Foreground icon + label + action pill + live readout / inline Unlock pill
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val iconBoxModifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        color = if (isDimmed) Color.White.copy(alpha = 0.08f) else accent.copy(alpha = 0.20f),
                        shape = CircleShape
                    )
                    .let { base ->
                        if (onIconClick != null) base.clickable(role = Role.Button, onClick = onIconClick)
                        else base
                    }
                Box(
                    modifier = iconBoxModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = iconContentDescription,
                        tint = if (isDimmed) TextSecondary else accent,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDimmed) TextSecondary else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (actionBadgeText != null && onActionBadgeClick != null) {
                    val badgeTint = actionBadgeAccent ?: accent
                    Surface(
                        onClick = onActionBadgeClick,
                        shape = RoundedCornerShape(999.dp),
                        color = badgeTint.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.60f)),
                        modifier = if (actionBadgeTag != null) Modifier.testTag(actionBadgeTag) else Modifier
                    ) {
                        Text(
                            text = actionBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = badgeTint,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (unlockBadgeText != null && onUnlockClick != null) {
                    Surface(
                        onClick = onUnlockClick,
                        shape = RoundedCornerShape(999.dp),
                        color = HardcoreGold.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.65f)),
                        modifier = if (unlockBadgeTag != null) Modifier.testTag(unlockBadgeTag) else Modifier
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = HardcoreGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = unlockBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = HardcoreGold
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        if (showFocusRing && isFocused && enabled) {
                            Text(
                                text = "‹",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = effectiveAccent.copy(alpha = 0.90f)
                            )
                        }
                        Text(
                            text = valueText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isDimmed) TextSecondary else TextPrimary
                        )
                        if (showFocusRing && isFocused && enabled) {
                            Text(
                                text = "›",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = effectiveAccent.copy(alpha = 0.90f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BladeQuickToggleTile(
    label: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    isActive: Boolean,
    isFocused: Boolean,
    showFocusRing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topBg by animateColorAsState(
        targetValue = when {
            showFocusRing -> lerp(Color(0xFF1A2236), accent, 0.28f).copy(alpha = 0.94f)
            isActive -> accent.copy(alpha = 0.18f)
            else -> Color(0xFF171E2E).copy(alpha = 0.72f)
        },
        animationSpec = tween(durationMillis = 150),
        label = "blade_tile_top_bg"
    )
    val bottomBg by animateColorAsState(
        targetValue = when {
            showFocusRing -> lerp(Color(0xFF0E131F), accent, 0.14f).copy(alpha = 0.96f)
            isActive -> accent.copy(alpha = 0.08f)
            else -> Color(0xFF0E131F).copy(alpha = 0.85f)
        },
        animationSpec = tween(durationMillis = 150),
        label = "blade_tile_bot_bg"
    )
    val tileShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .koreConsoleFocusHalo(
                focused = showFocusRing,
                shape = tileShape,
                accentColor = accent,
                borderWidth = 1.8.dp,
                focusedScale = 1.02f,
                restingBorderColor = if (isActive) accent.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.08f),
                restingBorderWidth = 1.dp,
                enableShimmer = false,
                enable3dTilt = false
            )
            .clip(tileShape)
            .background(Brush.verticalGradient(listOf(topBg, bottomBg)))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        // Left active indicator bar
        if (isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(vertical = 10.dp)
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(accent)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(
                        color = if (isActive || showFocusRing) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.07f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive || showFocusRing) accent else TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive || isFocused) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = when {
                        isActive -> accent
                        showFocusRing -> TextPrimary.copy(alpha = 0.82f)
                        else -> TextMuted
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BladeControllerFooter(
    activeTarget: BladeFocusTarget?,
    canWriteSettings: Boolean,
    isMediaMuted: Boolean,
    isDualScreenActive: Boolean = false,
    buttonLayout: FaceButtonLayout = FaceButtonLayout.NINTENDO
) {
    // Physical printed keycaps: Nintendo/AYN auto-swaps signals so A=Confirm, B=Close; Xbox also displays A=Confirm, B=Close
    val confirmKey = "A"
    val closeKey = "B"
    val hints: List<Pair<String, String>> = when (activeTarget) {
        BladeFocusTarget.Brightness -> when {
            canWriteSettings && isDualScreenActive -> listOf(
                "◄►" to "Adjust",
                confirmKey to "Split",
                closeKey to "Close"
            )
            canWriteSettings -> listOf("◄►" to "Adjust", closeKey to "Close")
            else -> listOf(confirmKey to "Unlock", closeKey to "Close")
        }
        BladeFocusTarget.TopBrightness,
        BladeFocusTarget.BottomBrightness -> listOf(
            "◄►" to "Adjust",
            confirmKey to "Sync",
            closeKey to "Close"
        )
        BladeFocusTarget.Volume -> listOf(
            "◄►" to "Adjust",
            confirmKey to if (isMediaMuted) "Unmute" else "Mute",
            closeKey to "Close"
        )
        BladeFocusTarget.MediaPlayPause -> listOf(
            "◄►" to "Skip",
            confirmKey to "Play/Pause",
            closeKey to "Close"
        )
        BladeFocusTarget.UnlockNotifications -> listOf(confirmKey to "Grant", closeKey to "Close")
        BladeFocusTarget.ClearNotifications -> listOf(confirmKey to "Clear All", closeKey to "Close")
        is BladeFocusTarget.NotificationItem -> listOf(confirmKey to "Dismiss", closeKey to "Close")
        else -> listOf(confirmKey to "Toggle", closeKey to "Close")
    }

    val confirmTint = if (buttonLayout.isNintendoLike) Color(0xFFFF5E7E) else CloudEmerald
    val closeTint = if (buttonLayout.isNintendoLike) HardcoreGold else AlertCrimson

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        hints.forEach { (key, label) ->
            val isSingleLetter = key.length == 1
            val keyAccent = when (key) {
                confirmKey -> confirmTint
                closeKey -> closeTint
                else -> Color.White.copy(alpha = 0.72f)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    shape = if (isSingleLetter) CircleShape else RoundedCornerShape(999.dp),
                    color = keyAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, keyAccent.copy(alpha = 0.50f)),
                    modifier = if (isSingleLetter) Modifier.size(19.dp) else Modifier
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = if (isSingleLetter) Modifier else Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = key,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (isSingleLetter) keyAccent else TextPrimary,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

private fun formatCurrentClock(): String {
    return runCatching {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    }.getOrDefault("--:--")
}

private fun formatCurrentDate(): String {
    return runCatching {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
    }.getOrDefault("")
}

