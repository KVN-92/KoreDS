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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.system.DeviceQuickStatus
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.TextPrimary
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF080C14).copy(alpha = 0.84f),
                        0.68f to Color(0xFF080C14).copy(alpha = 0.45f),
                        1.0f to Color.Transparent
                    )
                )
            )
            .drawBehind {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.04f),
                            animatedActiveAccent.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.04f)
                        )
                    ),
                    start = Offset(0f, size.height - 1f),
                    end = Offset(size.width, size.height - 1f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .testTag("kore_unified_slim_top_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top-left [LB] [Pages] [RB] cluster uses all remaining width not occupied by right-side items
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("kore_landscape_top_page_bar")
            ) {
                AnimatedVisibility(
                    visible = inputMode == ShellInputMode.CONTROLLER,
                    enter = fadeIn(tween(140)) + expandHorizontally(tween(140), expandFrom = Alignment.Start),
                    exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120), shrinkTowards = Alignment.Start)
                ) {
                    ShoulderCapBadge(
                        label = "LB",
                        accent = animatedActiveAccent,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(tabScrollState),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        tabs.forEach { descriptor ->
                            key(descriptor.tab) {
                                KoreTopBarTabItem(
                                    descriptor = descriptor,
                                    selected = currentTab == descriptor.tab,
                                    activeAccent = animatedActiveAccent,
                                    reduceMotion = reduceMotion,
                                    hasActiveDownloadsOrJobs = hasActiveDownloadsOrJobs,
                                    onSelect = { onSelectTab(descriptor.tab) }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = inputMode == ShellInputMode.CONTROLLER,
                    enter = fadeIn(tween(140)) + expandHorizontally(tween(140), expandFrom = Alignment.Start),
                    exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120), shrinkTowards = Alignment.Start)
                ) {
                    ShoulderCapBadge(
                        label = "RB",
                        accent = animatedActiveAccent,
                        modifier = Modifier.padding(start = 2.dp)
                    )
                }
            }

            val connectedBt = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
            val showBattery = showSystemStatus && batteryPercent != null && batteryPercent in 0..100
            if (pageBadgeText != null || (showSingleScreenUtilities && connectedBt != null) || showSystemStatus || trailingActions != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (pageBadgeText != null) {
                        Surface(
                            color = Color(0xFF101624).copy(alpha = 0.78f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, animatedActiveAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.testTag("home_console_page_badge")
                        ) {
                            Text(
                                text = pageBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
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

                    if (showSingleScreenUtilities && connectedBt != null) {
                        Surface(
                            color = CloudEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.48f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bluetooth,
                                    contentDescription = null,
                                    tint = CloudEmerald,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = connectedBt.batteryPercent?.let { "$it%" } ?: "BT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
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
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextPrimary.copy(alpha = 0.84f),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }

                    val resolvedBattery = batteryPercent
                    if (showSystemStatus && resolvedBattery != null && resolvedBattery in 0..100) {
                        val batteryAccent = when {
                            isBatteryCharging || resolvedBattery > 25 -> CloudEmerald
                            resolvedBattery in 16..25 -> HardcoreGold
                            else -> AlertCrimson
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = batteryAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, batteryAccent.copy(alpha = 0.42f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBatteryCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                                    contentDescription = null,
                                    tint = batteryAccent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "$resolvedBattery%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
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

                    if (trailingActions != null) {
                        trailingActions()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KoreTopBarTabItem(
    descriptor: KoreTabDescriptor,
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
        targetValue = if (selected) 10.dp else 4.dp,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "tab_pad_${descriptor.tab.name}"
    )
    val iconScaleState = animateFloatAsState(
        targetValue = if (selected || reduceMotion) 1.0f else 0.82f,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "tab_icon_scale_${descriptor.tab.name}"
    )
    val glowAlphaState = animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(durationMillis = animMs, easing = FastOutSlowInEasing),
        label = "tab_glow_alpha_${descriptor.tab.name}"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) activeAccent else TextPrimary.copy(alpha = 0.50f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 170),
        label = "tab_tint_${descriptor.tab.name}"
    )

    Box(
        modifier = Modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .drawBehind {
                val glowAlpha = glowAlphaState.value
                if (glowAlpha > 0.01f && size.width > 2f && size.height > 2f) {
                    val rx = (size.width * 0.68f).coerceAtLeast(34.dp.toPx())
                    val ry = (size.height * 0.54f).coerceAtLeast(20.dp.toPx())
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    withTransform({
                        scale(
                            scaleX = 1f,
                            scaleY = (ry / rx).coerceAtLeast(0.08f),
                            pivot = center
                        )
                    }) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.00f to activeAccent.copy(alpha = 0.40f * glowAlpha),
                                0.36f to activeAccent.copy(alpha = 0.22f * glowAlpha),
                                0.72f to activeAccent.copy(alpha = 0.08f * glowAlpha),
                                1.00f to Color.Transparent,
                                center = center,
                                radius = rx
                            ),
                            radius = rx,
                            center = center
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(10.dp))
            .heightIn(min = 42.dp)
            .widthIn(min = 40.dp)
            .clickable(role = Role.Tab, onClick = onSelect)
            .semantics { this.selected = selected }
            .padding(horizontal = horizontalPadding)
            .testTag(descriptor.testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(22.dp),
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
                        tint = contentTint,
                        modifier = Modifier
                            .size(21.dp)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = descriptor.shortLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = contentTint,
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
    Surface(
        color = Color(0xFF101624).copy(alpha = 0.78f),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.35.sp
            ),
            color = accent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

