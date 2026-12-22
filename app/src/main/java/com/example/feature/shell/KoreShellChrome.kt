package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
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
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.TextPrimary
import kotlin.math.abs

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
 * Borderless, far-top-left condensed pages bar:
 * - Unfocused tabs render as clean monochrome outlined icons only (preserving 48.dp touch targets).
 * - Active tab expands smoothly to show its filled icon + title tinted in its unique signature
 *   per-page OLED accent color, illuminated by an unclipped 2D four-edge feathered radial glow.
 * - No outer pill box, no border, and no bottom hairline divider line.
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
    val primary = MaterialTheme.colorScheme.primary
    val tabBoundsPx = remember { mutableStateMapOf<KoreTab, Pair<Float, Float>>() }

    val activeDescriptor = remember(tabs, currentTab) {
        tabs.firstOrNull { it.tab == currentTab } ?: tabs.firstOrNull()
    }
    val animatedActiveAccent by animateColorAsState(
        targetValue = activeDescriptor?.accentColor ?: primary,
        animationSpec = tween(durationMillis = 180),
        label = "top_bar_active_accent"
    )

    LaunchedEffect(tabs) {
        val visibleSet = tabs.mapTo(HashSet()) { it.tab }
        tabBoundsPx.keys.retainAll(visibleSet)
    }

    val activeBounds = tabBoundsPx[currentTab]
    val animatedGlowCenterX by animateFloatAsState(
        targetValue = activeBounds?.let { it.first + it.second * 0.5f } ?: 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "top_bar_glow_center_x"
    )
    val animatedGlowWidth by animateFloatAsState(
        targetValue = activeBounds?.second ?: 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "top_bar_glow_width"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .testTag("kore_unified_slim_top_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Condensed far-top-left [LB] [Pages] [RB] cluster (intrinsic width, scrollable on narrow splits)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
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

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(tabScrollState),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.drawBehind {
                            if (activeBounds != null && animatedGlowWidth > 2f && size.height > 2f) {
                                val rx = (animatedGlowWidth * 0.64f).coerceAtLeast(32.dp.toPx())
                                val ry = (size.height * 0.46f).coerceAtLeast(18.dp.toPx())
                                val center = Offset(animatedGlowCenterX, size.height * 0.5f)
                                withTransform({
                                    scale(
                                        scaleX = 1f,
                                        scaleY = (ry / rx).coerceAtLeast(0.08f),
                                        pivot = center
                                    )
                                }) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            0.00f to animatedActiveAccent.copy(alpha = 0.28f),
                                            0.38f to animatedActiveAccent.copy(alpha = 0.16f),
                                            0.72f to animatedActiveAccent.copy(alpha = 0.06f),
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
                    ) {
                        tabs.forEach { descriptor ->
                            val selected = currentTab == descriptor.tab
                            val fullLabel = stringResource(descriptor.labelRes)
                            val bringIntoViewRequester = remember { BringIntoViewRequester() }

                            LaunchedEffect(selected) {
                                if (selected) {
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
                            val activeAccent = descriptor.accentColor
                            val iconTint by animateColorAsState(
                                targetValue = if (selected) {
                                    activeAccent
                                } else {
                                    TextPrimary.copy(alpha = 0.45f)
                                },
                                animationSpec = tween(170),
                                label = "tab_icon_tint_${descriptor.tab.name}"
                            )
                            val labelTint by animateColorAsState(
                                targetValue = if (selected) {
                                    activeAccent
                                } else {
                                    TextPrimary.copy(alpha = 0.45f)
                                },
                                animationSpec = tween(170),
                                label = "tab_label_tint_${descriptor.tab.name}"
                            )

                            Box(
                                modifier = Modifier
                                    .bringIntoViewRequester(bringIntoViewRequester)
                                    .onGloballyPositioned { coords ->
                                        val posX = coords.positionInParent().x
                                        val w = coords.size.width.toFloat()
                                        val existing = tabBoundsPx[descriptor.tab]
                                        if (existing == null ||
                                            abs(existing.first - posX) > 0.5f ||
                                            abs(existing.second - w) > 0.5f
                                        ) {
                                            tabBoundsPx[descriptor.tab] = posX to w
                                        }
                                    }
                                    .heightIn(min = 48.dp)
                                    .widthIn(min = 48.dp)
                                    .clickable(role = Role.Tab) { onSelectTab(descriptor.tab) }
                                    .semantics { this.selected = selected }
                                    .padding(horizontal = if (selected) 10.dp else 4.dp)
                                    .testTag(descriptor.testTag),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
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
                                            modifier = Modifier.size(if (selected) 18.dp else 17.dp)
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

                                    AnimatedVisibility(
                                        visible = selected,
                                        enter = fadeIn(tween(170)) + expandHorizontally(
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        ),
                                        exit = fadeOut(tween(130)) + shrinkHorizontally(tween(150))
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = descriptor.shortLabel,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = labelTint,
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

            // Open black space pushing optional right-side badges cleanly to the far right
            Spacer(modifier = Modifier.weight(1f))

            // Optional inline contextual shelf actions (when provided)
            if (shelfActions.isNotEmpty()) {
                val shelfScrollState = rememberScrollState()
                Row(
                    modifier = Modifier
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

            if (pageBadgeText != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, animatedActiveAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("home_console_page_badge")
                ) {
                    Text(
                        text = pageBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = animatedActiveAccent,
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
