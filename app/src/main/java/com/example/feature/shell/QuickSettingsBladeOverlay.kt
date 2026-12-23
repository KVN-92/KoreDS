package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.service.CompanionMediaState
import com.example.service.CompanionNotificationItem
import com.example.system.DeviceQuickStatus
import com.example.system.SystemPermissionState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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

    val infiniteTransition = rememberInfiniteTransition(label = "top_right_notif_pulse")
    val slowPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "top_right_notif_alpha"
    )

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
                    colors = listOf(Color.Transparent, KoreCyan.copy(alpha = 0.65f)),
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
                        KoreCyan.copy(alpha = 0f),
                        Color.White,
                        KoreCyan,
                        KoreCyan.copy(alpha = 0f)
                    ),
                    startY = startY,
                    endY = endY
                ),
                topLeft = Offset(rightX - barWidthPx, startY),
                size = Size(barWidthPx, segHeight)
            )
        } else if (hasUnreadNotifications) {
            // Persistent slow-breathing top-right corner beacon (vertical + subtle top-edge corner wrap)
            val verticalSpan = (size.height * 0.17f).coerceIn(48.dp.toPx(), 96.dp.toPx())
            val horizontalSpan = (size.width * 0.08f).coerceIn(36.dp.toPx(), 72.dp.toPx())

            // Right bezel top-corner glow bloom
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, KoreCyan.copy(alpha = 0.55f * slowPulseAlpha)),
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
                        KoreCyan.copy(alpha = 0.92f * slowPulseAlpha),
                        KoreCyan.copy(alpha = 0f)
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
                        KoreCyan.copy(alpha = 0f),
                        KoreCyan.copy(alpha = 0.85f * slowPulseAlpha),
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

/**
 * Right-Side Quick Settings Blade Overlay on the primary screen:
 * - Touch-mode-only slim right-edge pull handle + swipe-in gesture (hidden in controller mode)
 * - Slide-over ~320dp dark OLED drawer dimming the background scrim
 * - Live Clock, Battery %, Bluetooth status, inline Unlock prompts for missing permissions
 * - Brightness & Media Volume sliders (5% D-pad Left/Right steps + touch drag + quick Mute)
 * - Strictly 4 quick toggles: Swap Screens, Sleep 2nd Screen (dual-screen active), Bluetooth, Wi-Fi
 * - Now Playing mini bar + scrollable dismissible notifications list with Clear All
 */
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Live clock ticking every 15s while open
    var clockLabel by remember { mutableStateOf(formatCurrentClock()) }
    LaunchedEffect(isOpen) {
        if (isOpen) {
            while (true) {
                clockLabel = formatCurrentClock()
                delay(15_000L)
            }
        }
    }

    // Build controller focus index order dynamically based on visible controls
    val focusSlots = remember(
        isDualScreenActive,
        showMediaAndTicker,
        mediaState.isActive,
        recentNotifications.size,
        permissionState.hasNotificationListenerAccess
    ) {
        buildList {
            add(BladeFocusSlot.BRIGHTNESS)
            add(BladeFocusSlot.VOLUME)
            if (isDualScreenActive) {
                add(BladeFocusSlot.TOGGLE_SWAP)
                add(BladeFocusSlot.TOGGLE_SLEEP)
            }
            add(BladeFocusSlot.TOGGLE_BLUETOOTH)
            add(BladeFocusSlot.TOGGLE_WIFI)
            add(BladeFocusSlot.TOGGLE_DND)
            add(BladeFocusSlot.TOGGLE_COMPANION)
            if (showMediaAndTicker && mediaState.isActive) {
                add(BladeFocusSlot.MEDIA_PLAY_PAUSE)
            }
            if (showMediaAndTicker && recentNotifications.isNotEmpty()) {
                add(BladeFocusSlot.CLEAR_NOTIFICATIONS)
            }
        }
    }
    var focusedIndex by remember(isOpen) { mutableIntStateOf(0) }
    val activeSlot = focusSlots.getOrNull(focusedIndex.coerceIn(0, (focusSlots.size - 1).coerceAtLeast(0)))

    LaunchedEffect(isOpen, bladeNavEvents, focusSlots, permissionState.canWriteSystemSettings) {
        if (!isOpen) return@LaunchedEffect
        bladeNavEvents.collect { event ->
            val currentSlot = focusSlots.getOrNull(
                focusedIndex.coerceIn(0, (focusSlots.size - 1).coerceAtLeast(0))
            )
            when (event) {
                GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> {
                    val next = (focusedIndex - 1).coerceAtLeast(0)
                    if (next != focusedIndex) {
                        focusedIndex = next
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                    } else {
                        HapticHelper.performBoundaryThud(context, hapticsEnabled)
                    }
                }
                GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                    val next = (focusedIndex + 1).coerceAtMost((focusSlots.size - 1).coerceAtLeast(0))
                    if (next != focusedIndex) {
                        focusedIndex = next
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                    } else {
                        HapticHelper.performBoundaryThud(context, hapticsEnabled)
                    }
                }
                GridNavEvent.MOVE_LEFT -> {
                    when (currentSlot) {
                        BladeFocusSlot.BRIGHTNESS -> {
                            if (permissionState.canWriteSystemSettings) {
                                onStepBrightness(-5)
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                            }
                        }
                        BladeFocusSlot.VOLUME -> {
                            onStepVolume(-5)
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                        }
                        BladeFocusSlot.MEDIA_PLAY_PAUSE -> {
                            onMediaPrev()
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                        }
                        else -> Unit
                    }
                }
                GridNavEvent.MOVE_RIGHT -> {
                    when (currentSlot) {
                        BladeFocusSlot.BRIGHTNESS -> {
                            if (permissionState.canWriteSystemSettings) {
                                onStepBrightness(5)
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                            }
                        }
                        BladeFocusSlot.VOLUME -> {
                            onStepVolume(5)
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                        }
                        BladeFocusSlot.MEDIA_PLAY_PAUSE -> {
                            onMediaNext()
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                        }
                        else -> Unit
                    }
                }
                GridNavEvent.CONFIRM -> {
                    HapticHelper.performConfirmClick(context, hapticsEnabled)
                    when (currentSlot) {
                        BladeFocusSlot.BRIGHTNESS -> {
                            if (!permissionState.canWriteSystemSettings) {
                                onRequestBrightnessPermission()
                            }
                        }
                        BladeFocusSlot.VOLUME -> onToggleMute()
                        BladeFocusSlot.TOGGLE_SWAP -> onToggleSwapScreens()
                        BladeFocusSlot.TOGGLE_SLEEP -> onToggleSleepSecondScreen()
                        BladeFocusSlot.TOGGLE_BLUETOOTH -> onBluetoothAction()
                        BladeFocusSlot.TOGGLE_WIFI -> onWifiAction()
                        BladeFocusSlot.TOGGLE_DND -> onToggleAutoGamingDnd()
                        BladeFocusSlot.TOGGLE_COMPANION -> onToggleGameCompanion()
                        BladeFocusSlot.MEDIA_PLAY_PAUSE -> onMediaPlayPause()
                        BladeFocusSlot.CLEAR_NOTIFICATIONS -> onClearAllNotifications()
                        null -> Unit
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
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
                    Surface(
                        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                        color = if (hasUnreadNotifications) {
                            KoreCyan.copy(alpha = 0.85f)
                        } else {
                            Color.White.copy(alpha = 0.32f)
                        },
                        modifier = Modifier
                            .width(4.dp)
                            .height(52.dp)
                    ) {}
                }
            }
        }

        // 3. Dimmed Backdrop Scrim
        AnimatedVisibility(
            visible = isOpen,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AmoledBlack.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClose
                    )
                    .testTag("quick_blade_backdrop")
            )
        }

        // 4. Right-Side Slide-Over OLED Quick Settings Blade (~320dp)
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(tween(220)) { it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(190)) { it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
                color = Color(0xFF0A0D13),
                border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.28f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .width(324.dp)
                    .fillMaxHeight()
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header: Clock, Battery, BT status & Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = clockLabel,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.testTag("quick_blade_clock")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BatteryStd,
                                        contentDescription = null,
                                        tint = CloudEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "$batteryPercent%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val btDevice = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bluetooth,
                                        contentDescription = null,
                                        tint = if (btDevice != null) KoreCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = btDevice?.let {
                                            it.batteryPercent?.let { pct -> "${it.name} ($pct%)" } ?: it.name
                                        } ?: "Bluetooth",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (btDevice != null) KoreCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("quick_blade_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Quick Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Inline Unlock Prompts for Missing Permissions
                        if (!permissionState.canWriteSystemSettings ||
                            !permissionState.hasNotificationListenerAccess ||
                            !permissionState.hasBluetoothConnect
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!permissionState.canWriteSystemSettings) {
                                    BladeUnlockBanner(
                                        label = "Unlock Brightness Control",
                                        onClick = onRequestBrightnessPermission,
                                        tag = "quick_blade_unlock_brightness"
                                    )
                                }
                                if (!permissionState.hasNotificationListenerAccess && showMediaAndTicker) {
                                    BladeUnlockBanner(
                                        label = "Unlock Media & Notifications",
                                        onClick = onRequestNotificationAccess,
                                        tag = "quick_blade_unlock_notifications"
                                    )
                                }
                                if (!permissionState.hasBluetoothConnect) {
                                    BladeUnlockBanner(
                                        label = "Unlock Bluetooth Status",
                                        onClick = onRequestBluetoothPermission,
                                        tag = "quick_blade_unlock_bluetooth"
                                    )
                                }
                            }
                        }

                        // Brightness Slider
                        val brightnessPct = ((deviceQuickStatus.brightnessLevel / 255f) * 100f)
                            .roundToInt()
                            .coerceIn(4, 100)
                        BladeSliderCard(
                            title = "Brightness",
                            valueText = "$brightnessPct%",
                            icon = Icons.Default.Brightness6,
                            accent = HardcoreGold,
                            value = deviceQuickStatus.brightnessLevel.toFloat().coerceIn(10f, 255f),
                            valueRange = 10f..255f,
                            enabled = permissionState.canWriteSystemSettings,
                            isFocused = activeSlot == BladeFocusSlot.BRIGHTNESS,
                            onValueChange = { onBrightnessChanged(it.roundToInt()) },
                            onIconClick = if (!permissionState.canWriteSystemSettings) onRequestBrightnessPermission else null,
                            modifier = Modifier.testTag("quick_blade_brightness_slider")
                        )

                        // Media Volume Slider with Quick Mute
                        BladeSliderCard(
                            title = if (deviceQuickStatus.isMediaMuted) "Media Volume (Muted)" else "Media Volume",
                            valueText = if (deviceQuickStatus.isMediaMuted) "MUTED" else "${deviceQuickStatus.mediaVolumePercent}%",
                            icon = if (deviceQuickStatus.isMediaMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            accent = KoreCyan,
                            value = if (deviceQuickStatus.isMediaMuted) 0f else deviceQuickStatus.mediaVolumePercent.toFloat(),
                            valueRange = 0f..100f,
                            enabled = true,
                            isFocused = activeSlot == BladeFocusSlot.VOLUME,
                            onValueChange = { onVolumePercentChanged(it.roundToInt()) },
                            onIconClick = onToggleMute,
                            iconContentDescription = if (deviceQuickStatus.isMediaMuted) "Unmute Media" else "Mute Media",
                            modifier = Modifier.testTag("quick_blade_volume_slider")
                        )

                        // Strictly 4 Quick Toggles (Swap & Sleep only when dual-screen active, plus Bluetooth & Wi-Fi)
                        if (isDualScreenActive) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                BladeQuickToggleTile(
                                    label = "Swap Screens",
                                    icon = Icons.Default.SwapHoriz,
                                    accent = ScrapeLavender,
                                    isActive = swapScreensActive,
                                    isFocused = activeSlot == BladeFocusSlot.TOGGLE_SWAP,
                                    onClick = onToggleSwapScreens,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_blade_toggle_swap")
                                )
                                BladeQuickToggleTile(
                                    label = if (isSecondaryManuallySleeping) "Wake 2nd" else "Sleep 2nd",
                                    icon = if (isSecondaryManuallySleeping) Icons.Default.Visibility else Icons.Default.Bedtime,
                                    accent = SoftcoreSky,
                                    isActive = isSecondaryManuallySleeping,
                                    isFocused = activeSlot == BladeFocusSlot.TOGGLE_SLEEP,
                                    onClick = onToggleSleepSecondScreen,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_blade_toggle_sleep")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BladeQuickToggleTile(
                                label = "Bluetooth",
                                icon = Icons.Default.Bluetooth,
                                accent = KoreCyan,
                                isActive = deviceQuickStatus.connectedBluetoothDevices.isNotEmpty(),
                                isFocused = activeSlot == BladeFocusSlot.TOGGLE_BLUETOOTH,
                                onClick = onBluetoothAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_blade_toggle_bluetooth")
                            )
                            BladeQuickToggleTile(
                                label = "Wi-Fi",
                                icon = Icons.Default.Wifi,
                                accent = CloudEmerald,
                                isActive = false,
                                isFocused = activeSlot == BladeFocusSlot.TOGGLE_WIFI,
                                onClick = onWifiAction,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_blade_toggle_wifi")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BladeQuickToggleTile(
                                label = if (autoGamingDndActive) "DND On" else "Gaming DND",
                                icon = Icons.Default.DoNotDisturbOn,
                                accent = HardcoreGold,
                                isActive = autoGamingDndActive,
                                isFocused = activeSlot == BladeFocusSlot.TOGGLE_DND,
                                onClick = onToggleAutoGamingDnd,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_blade_toggle_dnd")
                            )
                            BladeQuickToggleTile(
                                label = if (gameCompanionActive) "Companion On" else "Companion",
                                icon = Icons.Default.DashboardCustomize,
                                accent = ScrapeLavender,
                                isActive = gameCompanionActive,
                                isFocused = activeSlot == BladeFocusSlot.TOGGLE_COMPANION,
                                onClick = onToggleGameCompanion,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_blade_toggle_companion")
                            )
                        }

                        // Compact Now Playing & Notifications (respecting showMediaAndTicker)
                        if (showMediaAndTicker) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                            if (mediaState.isActive) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (activeSlot == BladeFocusSlot.MEDIA_PLAY_PAUSE) {
                                        KoreCyan.copy(alpha = 0.16f)
                                    } else {
                                        Color.White.copy(alpha = 0.05f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (activeSlot == BladeFocusSlot.MEDIA_PLAY_PAUSE) KoreCyan else Color.White.copy(alpha = 0.1f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_blade_now_playing")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = KoreCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mediaState.title.ifBlank { "Now Playing" },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (mediaState.artist.isNotBlank()) {
                                                Text(
                                                    text = mediaState.artist,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(onClick = onMediaPrev) {
                                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous track", tint = Color.White)
                                        }
                                        IconButton(onClick = onMediaPlayPause) {
                                            Icon(
                                                imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                                                tint = KoreCyan
                                            )
                                        }
                                        IconButton(onClick = onMediaNext) {
                                            Icon(Icons.Default.SkipNext, contentDescription = "Next track", tint = Color.White)
                                        }
                                    }
                                }
                            }

                            // Notifications Header + Clear All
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
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "NOTIFICATIONS (${recentNotifications.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SoftcoreSky
                                    )
                                }
                                if (recentNotifications.isNotEmpty()) {
                                    TextButton(
                                        onClick = onClearAllNotifications,
                                        modifier = Modifier.testTag("quick_blade_clear_notifications")
                                    ) {
                                        Text(
                                            text = "Clear All",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (activeSlot == BladeFocusSlot.CLEAR_NOTIFICATIONS) {
                                                Color.White
                                            } else {
                                                KoreCyan
                                            }
                                        )
                                    }
                                }
                            }

                            if (recentNotifications.isEmpty()) {
                                Text(
                                    text = if (permissionState.hasNotificationListenerAccess) {
                                        "You're all caught up."
                                    } else {
                                        "Enable Notification Access above to see incoming alerts here."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    recentNotifications.forEach { item ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White.copy(alpha = 0.05f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("quick_blade_notif_${item.key}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${item.appLabel} • ${item.title}",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (item.text.isNotBlank()) {
                                                        Text(
                                                            text = item.text,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                IconButton(onClick = { onDismissNotification(item.key) }) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Dismiss notification",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Bottom controller legend hint
                    Text(
                        text = "D-Pad: Adjust • A: Toggle / Mute • START or B: Close",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private enum class BladeFocusSlot {
    BRIGHTNESS,
    VOLUME,
    TOGGLE_SWAP,
    TOGGLE_SLEEP,
    TOGGLE_BLUETOOTH,
    TOGGLE_WIFI,
    TOGGLE_DND,
    TOGGLE_COMPANION,
    MEDIA_PLAY_PAUSE,
    CLEAR_NOTIFICATIONS
}

@Composable
private fun BladeUnlockBanner(
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = HardcoreGold.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = HardcoreGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BladeSliderCard(
    title: String,
    valueText: String,
    icon: ImageVector,
    accent: Color,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    isFocused: Boolean,
    onValueChange: (Float) -> Unit,
    onIconClick: (() -> Unit)? = null,
    iconContentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isFocused) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f),
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) accent else Color.White.copy(alpha = 0.08f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onIconClick != null) {
                        IconButton(onClick = onIconClick) {
                            Icon(
                                imageVector = icon,
                                contentDescription = iconContentDescription,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun BladeQuickToggleTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    isActive: Boolean,
    isFocused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = when {
            isFocused -> accent.copy(alpha = 0.24f)
            isActive -> accent.copy(alpha = 0.16f)
            else -> Color.White.copy(alpha = 0.05f)
        },
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = when {
                isFocused -> accent
                isActive -> accent.copy(alpha = 0.55f)
                else -> Color.White.copy(alpha = 0.1f)
            }
        ),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        color = if (isActive || isFocused) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isActive || isFocused) accent else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun formatCurrentClock(): String {
    return runCatching {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    }.getOrDefault("--:--")
}
