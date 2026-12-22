package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.system.DeviceQuickStatus
import com.example.ui.theme.CloudEmerald
import kotlin.math.roundToInt

@Immutable
data class HomeShelfActionSpec(
    val id: String,
    val label: String,
    val selected: Boolean = false,
    val icon: ImageVector? = null,
    val iconTint: Color? = null,
    val testTag: String? = null,
    val onClick: () -> Unit
)

/**
 * Full-width extended slim LB / RB top pages bar showing all visible pages
 * (`Home`, `Library`, `Android`, `Cloud`, `Trophies`, `Downloads`, `Settings`) with both icon and
 * label on every tab, a spring-animated sliding active glass pill + glowing bottom accent bar,
 * scrollable overflow safety on ultra-narrow multi-window splits, 48.dp touch targets, and an
 * active transfer dot on Downloads.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KoreUnifiedSlimTopBar(
    tabs: List<KoreTabDescriptor>,
    currentTab: KoreTab,
    inputMode: ShellInputMode,
    shelfActions: List<HomeShelfActionSpec>,
    focusedShelfIndex: Int?,
    pageBadgeText: String?,
    showSingleScreenUtilities: Boolean,
    deviceQuickStatus: DeviceQuickStatus,
    onSelectTab: (KoreTab) -> Unit,
    modifier: Modifier = Modifier,
    hasActiveDownloadsOrJobs: Boolean = false
) {
    val tabScrollState = rememberScrollState()
    val density = LocalDensity.current
    val primary = MaterialTheme.colorScheme.primary
    val tabBoundsPx = remember { mutableStateMapOf<KoreTab, Pair<Float, Float>>() }

    LaunchedEffect(tabs) {
        val visibleSet = tabs.mapTo(HashSet()) { it.tab }
        tabBoundsPx.keys.retainAll(visibleSet)
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxWidth()
            .testTag("kore_unified_slim_top_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Full-width extended LB / All Pages Track / RB bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(if (shelfActions.isEmpty()) 1f else 0.65f)
                        .testTag("kore_landscape_top_page_bar")
                ) {
                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(140)) + expandHorizontally(tween(140)),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120))
                    ) {
                        ShoulderCapBadge(
                            label = "LB",
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }

                    BoxWithConstraints(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val trackWidth = maxWidth
                        val tabCount = tabs.size.coerceAtLeast(1)
                        val distributeEvenly = trackWidth >= (tabCount * 64).dp
                        val compactLabels = trackWidth < (tabCount * 86).dp
                        val labelFontSize = if (compactLabels) 10.5.sp else 12.sp
                        val iconSize = if (compactLabels) 15.dp else 17.dp
                        val activeBounds = tabBoundsPx[currentTab]

                        val targetOffsetXDp = with(density) { (activeBounds?.first ?: 0f).toDp() }
                        val targetWidthDp = with(density) { (activeBounds?.second ?: 0f).toDp() }

                        val animatedPillX by animateDpAsState(
                            targetValue = targetOffsetXDp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "top_bar_sliding_pill_x"
                        )
                        val animatedPillWidth by animateDpAsState(
                            targetValue = targetWidthDp,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "top_bar_sliding_pill_width"
                        )

                        val trackContainerModifier = if (distributeEvenly) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier.horizontalScroll(tabScrollState)
                        }

                        Box(
                            modifier = trackContainerModifier,
                            contentAlignment = Alignment.CenterStart
                        ) {
                            // Spring-animated sliding glass capsule + bottom neon indicator
                            if (activeBounds != null && animatedPillWidth > 0.dp) {
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                x = with(density) { animatedPillX.toPx().roundToInt() },
                                                y = 0
                                            )
                                        }
                                        .width(animatedPillWidth)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    primary.copy(alpha = 0.22f),
                                                    primary.copy(alpha = 0.11f),
                                                    primary.copy(alpha = 0.20f)
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = primary.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth(0.62f)
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(primary)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = if (distributeEvenly) Modifier.fillMaxWidth() else Modifier
                            ) {
                                tabs.forEach { descriptor ->
                                    val selected = currentTab == descriptor.tab
                                    val fullLabel = stringResource(descriptor.labelRes)
                                    val bringIntoViewRequester = remember { BringIntoViewRequester() }

                                    LaunchedEffect(selected, distributeEvenly) {
                                        if (selected && !distributeEvenly) {
                                            runCatching { bringIntoViewRequester.bringIntoView() }
                                        }
                                    }

                                    val contentScale by animateFloatAsState(
                                        targetValue = if (selected) 1.04f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        ),
                                        label = "tab_scale_${descriptor.tab.name}"
                                    )
                                    val contentTint by animateColorAsState(
                                        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.62f),
                                        animationSpec = tween(170),
                                        label = "tab_tint_${descriptor.tab.name}"
                                    )
                                    val iconTint by animateColorAsState(
                                        targetValue = if (selected) primary else Color.White.copy(alpha = 0.58f),
                                        animationSpec = tween(170),
                                        label = "tab_icon_tint_${descriptor.tab.name}"
                                    )

                                    val tabWeightModifier = if (distributeEvenly) {
                                        Modifier.weight(1f)
                                    } else {
                                        Modifier
                                    }

                                    // Fallback highlight on initial unmeasured frame before layout settles
                                    val fallbackPillModifier = if (selected && activeBounds == null) {
                                        Modifier
                                            .background(
                                                primary.copy(alpha = 0.16f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .border(
                                                1.dp,
                                                primary.copy(alpha = 0.5f),
                                                RoundedCornerShape(12.dp)
                                            )
                                    } else {
                                        Modifier
                                    }

                                    Box(
                                        modifier = tabWeightModifier
                                            .bringIntoViewRequester(bringIntoViewRequester)
                                            .onGloballyPositioned { coords ->
                                                val posX = coords.positionInParent().x
                                                val w = coords.size.width.toFloat()
                                                val existing = tabBoundsPx[descriptor.tab]
                                                if (existing == null ||
                                                    kotlin.math.abs(existing.first - posX) > 0.5f ||
                                                    kotlin.math.abs(existing.second - w) > 0.5f
                                                ) {
                                                    tabBoundsPx[descriptor.tab] = posX to w
                                                }
                                            }
                                            .heightIn(min = 48.dp)
                                            .widthIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .then(fallbackPillModifier)
                                            .clickable(role = Role.Tab) { onSelectTab(descriptor.tab) }
                                            .semantics { this.selected = selected }
                                            .padding(horizontal = if (distributeEvenly) 4.dp else 9.dp)
                                            .testTag(descriptor.testTag),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(if (compactLabels) 4.dp else 5.dp),
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = contentScale
                                                scaleY = contentScale
                                            }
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
                                                    modifier = Modifier.size(iconSize)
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
                                            Text(
                                                text = descriptor.shortLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = labelFontSize,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = contentTint,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(140)) + expandHorizontally(tween(140)),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120))
                    ) {
                        ShoulderCapBadge(
                            label = "RB",
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }

                // Inline contextual shelf actions (when provided)
                if (shelfActions.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    val shelfScrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .weight(0.35f)
                            .horizontalScroll(shelfScrollState)
                            .testTag("library_shelves_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        shelfActions.forEachIndexed { index, action ->
                            val isControllerFocused = focusedShelfIndex == index
                            val bringIntoViewRequester = remember { BringIntoViewRequester() }
                            LaunchedEffect(isControllerFocused) {
                                if (isControllerFocused) {
                                    runCatching { bringIntoViewRequester.bringIntoView() }
                                }
                            }
                            SlimShelfActionPill(
                                action = action,
                                isControllerFocused = isControllerFocused,
                                modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester)
                            )
                        }
                    }
                }

                // Trailing utility cluster: optional page badge & Single-Screen BT indicator
                if (pageBadgeText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("home_console_page_badge")
                    ) {
                        Text(
                            text = pageBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                val connectedBt = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
                if (showSingleScreenUtilities && connectedBt != null) {
                    Surface(
                        color = CloudEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = null,
                                tint = CloudEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = connectedBt.batteryPercent?.let { "$it%" } ?: "BT",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudEmerald,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun SlimShelfActionPill(
    action: HomeShelfActionSpec,
    isControllerFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val containerColor = when {
        isControllerFocused -> primary.copy(alpha = 0.24f)
        action.selected -> primary.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
    }
    val borderColor = when {
        isControllerFocused -> primary
        action.selected -> primary.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val borderWidth = if (isControllerFocused) 2.dp else 1.dp
    val textColor = when {
        isControllerFocused || action.selected -> Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = action.onClick)
            .semantics { this.selected = action.selected }
            .let { base -> if (action.testTag != null) base.testTag(action.testTag) else base },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (action.icon != null) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = action.iconTint ?: if (action.selected || isControllerFocused) primary else textColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (action.selected || isControllerFocused) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShoulderCapBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
