package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.data.local.FaceButtonLayout
import com.example.system.DeviceQuickStatus
import com.example.ui.components.KoreConsoleIconPill
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.KoreOsIcons
import com.example.ui.components.KorePercentageBatteryIcon
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KoreHardwareShapes
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.SpaceGroteskDisplayFamily
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.accentColorForTab
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KoreUnifiedSlimTopBar(
    tabs: List<KoreTabDescriptor>,
    currentTab: KoreTab,
    inputMode: ShellInputMode,
    pageBadgeText: String?,
    showSingleScreenUtilities: Boolean,
    deviceQuickStatus: DeviceQuickStatus,
    onSelectTab: (KoreTab) -> Unit,
    modifier: Modifier = Modifier,
    hasActiveDownloadsOrJobs: Boolean = false,
    batteryPercent: Int? = null,
    isBatteryCharging: Boolean = false,
    showSystemStatus: Boolean = true,
    buttonLayout: FaceButtonLayout = FaceButtonLayout.NINTENDO,
    leadingActions: (@Composable RowScope.() -> Unit)? = null,
    trailingActions: (@Composable RowScope.() -> Unit)? = null
) {
    val tabScrollState = rememberScrollState()
    val osTheme = LocalKoreOsTheme.current
    val osAccent = osTheme.accent
    val reduceMotion = osTheme.reduceMotion

    val animatedActiveAccent by animateColorAsState(
        targetValue = osAccent,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
        label = "top_bar_active_accent"
    )

    val leftTriggerLabel = if (buttonLayout == FaceButtonLayout.XBOX) "LT" else "L2"
    val rightTriggerLabel = if (buttonLayout == FaceButtonLayout.XBOX) "RT" else "R2"

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(showSystemStatus) {
        if (!showSystemStatus) return@LaunchedEffect
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val clockLabel = remember(nowMillis / 30_000L) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(nowMillis))
    }

    val connectedBt = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
    val resolvedBattery = batteryPercent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF06070A).copy(alpha = 0.78f),
                        0.68f to Color(0xFF06070A).copy(alpha = 0.36f),
                        1.0f to Color.Transparent
                    )
                )
            )
            .drawBehind {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            animatedActiveAccent.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, size.height - 1f),
                    end = Offset(size.width, size.height - 1f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .testTag("kore_unified_slim_top_bar")
    ) {
        Layout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            content = {
                // Slot 0: Far Top-Left actions & Library Page X/Y badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (leadingActions != null) {
                        leadingActions()
                    }
                    if (pageBadgeText != null) {
                        Surface(
                            color = KoreConsoleTokens.GlassTop.copy(alpha = 0.84f),
                            shape = KoreHardwareShapes.Tag,
                            border = BorderStroke(1.dp, animatedActiveAccent.copy(alpha = 0.48f)),
                            modifier = Modifier.testTag("home_console_page_badge")
                        ) {
                            Text(
                                text = pageBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = animatedActiveAccent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Slot 1: Borderless Floating Typographic [L2/LT] Pages [R2/RT] rail
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.testTag("kore_landscape_top_page_bar")
                ) {
                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(140)) + expandHorizontally(tween(140), expandFrom = Alignment.Start),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120), shrinkTowards = Alignment.Start)
                    ) {
                        ShoulderCapBadge(
                            label = leftTriggerLabel,
                            accent = animatedActiveAccent,
                            modifier = Modifier.padding(end = 3.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .horizontalScroll(tabScrollState)
                            .padding(horizontal = 2.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { index, descriptor ->
                            key(descriptor.tab) {
                                val tabAccent = if (osTheme.perPageThemesEnabled) {
                                    accentColorForTab(descriptor.tab)
                                } else {
                                    animatedActiveAccent
                                }
                                KoreTopBarTabItem(
                                    descriptor = descriptor,
                                    tabIndex = index + 1,
                                    selected = currentTab == descriptor.tab,
                                    activeAccent = tabAccent,
                                    reduceMotion = reduceMotion,
                                    hasActiveDownloadsOrJobs = hasActiveDownloadsOrJobs,
                                    onSelect = { onSelectTab(descriptor.tab) }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(140)) + expandHorizontally(tween(140), expandFrom = Alignment.Start),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120), shrinkTowards = Alignment.Start)
                    ) {
                        ShoulderCapBadge(
                            label = rightTriggerLabel,
                            accent = animatedActiveAccent,
                            modifier = Modifier.padding(start = 3.dp)
                        )
                    }
                }

                // Slot 2: Far Top-Right bare status cluster (Wi-Fi, BT, Mono Clock, percentage-fill Battery + %)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (trailingActions != null) {
                        trailingActions()
                    }
                    if (showSingleScreenUtilities && deviceQuickStatus.isWifiConnected) {
                        Icon(
                            imageVector = KoreOsIcons.Wifi,
                            contentDescription = "Wi-Fi connected",
                            tint = TextPrimary.copy(alpha = 0.88f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (showSingleScreenUtilities && connectedBt != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = KoreOsIcons.Bluetooth,
                                contentDescription = "Bluetooth connected",
                                tint = CloudEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            connectedBt.batteryPercent?.let { btPct ->
                                Text(
                                    text = "$btPct%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = CloudEmerald,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (showSystemStatus) {
                        Text(
                            text = clockLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextPrimary.copy(alpha = 0.94f),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (showSystemStatus && resolvedBattery != null && resolvedBattery in 0..100) {
                        val batteryAccent = when {
                            isBatteryCharging || resolvedBattery > 25 -> CloudEmerald
                            resolvedBattery in 16..25 -> HardcoreGold
                            else -> AlertCrimson
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KorePercentageBatteryIcon(
                                percent = resolvedBattery,
                                isCharging = isBatteryCharging,
                                tint = batteryAccent,
                                width = 24.dp,
                                height = 13.dp
                            )
                            Text(
                                text = "$resolvedBattery%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = batteryAccent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        ) { measurables, constraints ->
            val maxW = constraints.maxWidth
            val minGap = 8.dp.roundToPx()
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            val maxLeadingW = (maxW * 0.26f).toInt().coerceAtLeast(88.dp.roundToPx()).coerceAtMost(maxW)

            val leadingPlaceable = measurables[0].measure(
                Constraints(
                    minWidth = 0,
                    maxWidth = maxLeadingW,
                    minHeight = 0,
                    maxHeight = constraints.maxHeight
                )
            )
            val trailingPlaceable = measurables[2].measure(loose)

            val leftOccupied = if (leadingPlaceable.width > 0) leadingPlaceable.width + minGap else 0
            val rightOccupied = if (trailingPlaceable.width > 0) trailingPlaceable.width + minGap else 0
            val availableCenterW = (maxW - leftOccupied - rightOccupied).coerceAtLeast(0)

            val centerPlaceable = measurables[1].measure(
                Constraints(
                    minWidth = 0,
                    maxWidth = availableCenterW,
                    minHeight = 0,
                    maxHeight = constraints.maxHeight
                )
            )

            val barHeight = maxOf(leadingPlaceable.height, centerPlaceable.height, trailingPlaceable.height)
                .coerceAtLeast(42.dp.roundToPx())

            val idealCenterX = (maxW - centerPlaceable.width) / 2
            val minCenterX = leftOccupied
            val maxCenterX = (maxW - rightOccupied - centerPlaceable.width).coerceAtLeast(minCenterX)
            val centerX = idealCenterX.coerceIn(minCenterX, maxCenterX)

            layout(maxW, barHeight) {
                leadingPlaceable.placeRelative(
                    x = 0,
                    y = (barHeight - leadingPlaceable.height) / 2
                )
                centerPlaceable.placeRelative(
                    x = centerX,
                    y = (barHeight - centerPlaceable.height) / 2
                )
                trailingPlaceable.placeRelative(
                    x = (maxW - trailingPlaceable.width).coerceAtLeast(0),
                    y = (barHeight - trailingPlaceable.height) / 2
                )
            }
        }
    }
}

@Composable
fun TopBarConsoleTitle(
    title: String,
    accent: Color,
    backButtonTestTag: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        KoreConsoleIconPill(
            icon = KoreOsIcons.Back,
            contentDescription = "Back",
            onClick = onBack,
            size = 26.dp,
            iconSize = 15.dp,
            tint = Color.White,
            accentColor = accent,
            modifier = Modifier.testTag(backButtonTestTag)
        )
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 14.dp)
                .background(accent)
        )
        Text(
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = SpaceGroteskDisplayFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            ),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("top_bar_console_title")
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KoreTopBarTabItem(
    descriptor: KoreTabDescriptor,
    tabIndex: Int,
    selected: Boolean,
    activeAccent: Color,
    reduceMotion: Boolean,
    hasActiveDownloadsOrJobs: Boolean,
    onSelect: () -> Unit
) {
    val fullLabel = stringResource(descriptor.labelRes)
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(selected) {
        if (selected) {
            runCatching { bringIntoViewRequester.bringIntoView() }
            if (!reduceMotion) {
                delay(195L)
                runCatching { bringIntoViewRequester.bringIntoView() }
            }
        }
    }

    val animMs = if (reduceMotion) 0 else 180
    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 10.dp else 7.dp,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "tab_pad_${descriptor.tab.name}"
    )
    val iconScaleState = animateFloatAsState(
        targetValue = if (selected || reduceMotion) 1.0f else 0.88f,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "tab_icon_scale_${descriptor.tab.name}"
    )
    val underlineAlphaState = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "tab_underline_alpha_${descriptor.tab.name}"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) activeAccent else TextPrimary.copy(alpha = 0.50f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 170),
        label = "tab_icon_tint_${descriptor.tab.name}"
    )

    Box(
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .drawBehind {
                val uAlpha = underlineAlphaState.value
                if (uAlpha > 0.01f && size.width > 8f) {
                    val barW = (size.width - 10.dp.toPx()).coerceAtLeast(18.dp.toPx())
                    val barH = 2.2.dp.toPx()
                    val left = (size.width - barW) * 0.5f
                    val top = size.height - barH - 2.dp.toPx()

                    // Soft vertical upward glow bloom behind active laser bar
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                activeAccent.copy(alpha = 0.30f * uAlpha)
                            ),
                            startY = top - 9.dp.toPx(),
                            endY = top + barH
                        ),
                        topLeft = Offset(left - 2.dp.toPx(), top - 9.dp.toPx()),
                        size = Size(barW + 4.dp.toPx(), 9.dp.toPx() + barH)
                    )
                    // Sharp square-edged bottom laser underline
                    drawRect(
                        color = activeAccent.copy(alpha = uAlpha),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH)
                    )
                }
            }
            .clip(KoreHardwareShapes.Tag)
            .heightIn(min = 42.dp)
            .widthIn(min = 38.dp)
            .clickable(role = Role.Tab, onClick = onSelect)
            .semantics { this.selected = selected }
            .padding(horizontal = horizontalPadding)
            .testTag(descriptor.testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(21.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = if (selected) {
                            descriptor.selectedIcon
                        } else {
                            descriptor.unselectedIcon
                        },
                        contentDescription = fullLabel,
                        tint = iconTint,
                        modifier = Modifier
                            .size(19.dp)
                            .graphicsLayer {
                                val s = iconScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                    )
                    if (descriptor.tab == KoreTab.DOWNLOADS && hasActiveDownloadsOrJobs) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(CloudEmerald)
                                .testTag("tab_downloads_active_dot")
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(tween(durationMillis = if (reduceMotion) 0 else 150, delayMillis = if (reduceMotion) 0 else 25)) + expandHorizontally(
                    animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Start
                ),
                exit = fadeOut(tween(durationMillis = if (reduceMotion) 0 else 100)) + shrinkHorizontally(
                    animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Start
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = String.format(Locale.US, "%02d", tabIndex),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = activeAccent.copy(alpha = 0.78f),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = descriptor.shortLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskDisplayFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.35.sp
                        ),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }
    }
}

@Composable
private fun ShoulderCapBadge(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val shape = KoreHardwareShapes.Keycap
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        KoreConsoleTokens.GlassTop.copy(alpha = 0.96f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.98f)
                    )
                )
            )
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.56f)), shape)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.30f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 1.dp.toPx())
                )
                val bevelH = 1.6.dp.toPx()
                drawRect(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(0f, size.height - bevelH),
                    size = Size(size.width, bevelH)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.45.sp,
                fontFeatureSettings = "tnum"
            ),
            color = accent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 3.dp)
        )
    }
}

