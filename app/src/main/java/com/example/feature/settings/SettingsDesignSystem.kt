package com.example.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Shared dynamic OS console accent used uniformly across every Settings section,
 * focus ring, top pill strip, switch, and action button.
 */
val SettingsAccent: Color
    @Composable get() = LocalKoreOsTheme.current.accent
val SettingsDividerColor: Color = Color.White.copy(alpha = 0.08f)

enum class SettingsActionButtonStyle {
    PRIMARY,
    SECONDARY,
    DANGER,
    SUCCESS
}

/**
 * Unified borderless flat Settings section container with crisp header, optional subtitle and
 * trailing badge, thin divider, and consistent vertical rhythm.
 */
@Composable
fun SettingsCard(
    title: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            icon()
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
        SettingsDivider()
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            content()
        }
    }
}

@Composable
fun SettingsDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        color = SettingsDividerColor,
        thickness = 1.dp
    )
}

@Composable
fun SettingsSubsectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = SettingsAccent
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.85.sp
        ),
        color = accent.copy(alpha = 0.88f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
fun SettingsToggleSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = SettingsAccent
) {
    val trackShape = RoundedCornerShape(999.dp)
    val trackBg by animateColorAsState(
        targetValue = when {
            checked && enabled -> accentColor.copy(alpha = 0.88f)
            checked -> accentColor.copy(alpha = 0.35f)
            enabled -> Color(0xFF0A0F1A)
            else -> SlateCard.copy(alpha = 0.72f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "console_switch_track"
    )
    val trackBorder by animateColorAsState(
        targetValue = when {
            checked && enabled -> accentColor
            checked -> accentColor.copy(alpha = 0.45f)
            enabled -> Color.White.copy(alpha = 0.16f)
            else -> HairlineBorder.copy(alpha = 0.45f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "console_switch_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = 500f
        ),
        label = "console_switch_thumb_offset"
    )
    val semanticModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
    } else {
        Modifier.semantics {
            role = Role.Switch
            toggleableState = ToggleableState(checked)
        }
    }

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(trackShape)
            .background(trackBg)
            .border(BorderStroke(1.dp, trackBorder), trackShape)
            .drawWithContent {
                drawContent()
                // Subtle top inner highlight or recessed glow
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (checked && enabled) 0.30f else 0.12f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 1.dp.toPx())
                )
            }
            .then(semanticModifier),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = when {
                            checked && enabled -> listOf(Color(0xFFFFFFFF), Color(0xFFD5DCE8))
                            enabled -> listOf(Color(0xFFC0CAD9), Color(0xFF7B879B))
                            else -> listOf(TextMuted.copy(alpha = 0.65f), TextMuted.copy(alpha = 0.45f))
                        }
                    )
                )
                .border(
                    BorderStroke(
                        width = 0.75.dp,
                        color = if (checked && enabled) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f)
                    ),
                    CircleShape
                )
        )
    }
}

/**
 * Unified selectable option pill used for segmented choices, presets, and filter selectors.
 * Sets Compose `selected` semantics so accessibility and Robolectric assertions stay accurate.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSubFocused: Boolean = false,
    accentColor: Color = SettingsAccent,
    leadingIcon: ImageVector? = null,
    countBadge: Int? = null
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(isSubFocused) {
        if (isSubFocused) {
            runCatching { bringIntoViewRequester.bringIntoView() }
        }
    }

    val shape = RoundedCornerShape(10.dp)
    val bgColor by animateColorAsState(
        targetValue = when {
            isSubFocused && selected -> accentColor.copy(alpha = 0.24f)
            selected -> accentColor.copy(alpha = 0.16f)
            isSubFocused -> accentColor.copy(alpha = 0.10f)
            else -> SlateElevated.copy(alpha = 0.62f)
        },
        animationSpec = tween(durationMillis = 150),
        label = "settings_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isSubFocused -> accentColor
            selected -> accentColor.copy(alpha = 0.85f)
            else -> HairlineBorder
        },
        animationSpec = tween(durationMillis = 150),
        label = "settings_pill_border"
    )
    val borderWidth = if (isSubFocused) 2.dp else if (selected) 1.5.dp else 1.dp

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .heightIn(min = 38.dp)
            .clip(shape)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (selected || isSubFocused) 0.28f else 0.12f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 1.dp.toPx())
                )
            }
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected || isSubFocused) accentColor else TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected || isSubFocused) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected || isSubFocused) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (countBadge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected) accentColor.copy(alpha = 0.28f) else ObsidianDeck.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) TextPrimary else TextMuted,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

/**
 * Horizontal top pill strip controlled via L1/R1 (LB/RB) shoulder bumpers instead of D-pad Up.
 * Displays subtle LB/RB cap badges when [showShoulderBadges] is true and keeps the active pill
 * scrolled into view.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun <T> SettingsTopPillsBar(
    items: List<T>,
    selectedItem: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    countFor: ((T) -> Int?)? = null,
    testTagFor: ((T) -> String)? = null,
    showShoulderBadges: Boolean = true,
    accentColor: Color = SettingsAccent
) {
    val activeIdx = items.indexOf(selectedItem).coerceAtLeast(0)
    val canStepLeft = activeIdx > 0
    val canStepRight = activeIdx < items.lastIndex

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A0F1A).copy(alpha = 0.76f))
            .border(BorderStroke(0.75.dp, Color.White.copy(alpha = 0.10f)), RoundedCornerShape(12.dp))
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 0.85.dp.toPx())
                )
            }
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showShoulderBadges) {
            SettingsShoulderCapBadge(
                label = "L1",
                enabled = canStepLeft,
                accentColor = accentColor,
                onClick = {
                    if (canStepLeft) onSelect(items[activeIdx - 1])
                }
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            var didInitialMount = remember { false }
            LaunchedEffect(Unit) { didInitialMount = true }
            items.forEach { item ->
                val isSelected = item == selectedItem
                val itemTag = testTagFor?.invoke(item)
                val bringIntoViewRequester = remember(item) { BringIntoViewRequester() }
                LaunchedEffect(isSelected) {
                    if (isSelected && didInitialMount) {
                        runCatching { bringIntoViewRequester.bringIntoView() }
                    }
                }
                val shape = RoundedCornerShape(9.dp)
                val bg by animateColorAsState(
                    targetValue = if (isSelected) accentColor.copy(alpha = 0.20f) else Color.Transparent,
                    animationSpec = tween(durationMillis = 150),
                    label = "top_pill_bg"
                )
                val border by animateColorAsState(
                    targetValue = if (isSelected) accentColor.copy(alpha = 0.9f) else HairlineBorder.copy(alpha = 0.75f),
                    animationSpec = tween(durationMillis = 150),
                    label = "top_pill_border"
                )
                Surface(
                    shape = shape,
                    color = bg,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, border),
                    modifier = Modifier
                        .bringIntoViewRequester(bringIntoViewRequester)
                        .heightIn(min = 34.dp)
                        .clip(shape)
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) { onSelect(item) }
                        .then(if (itemTag != null) Modifier.testTag(itemTag) else Modifier)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = labelFor(item),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) TextPrimary else TextSecondary,
                            maxLines = 1
                        )
                        val count = countFor?.invoke(item)
                        if (count != null) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) accentColor else TextMuted
                            )
                        }
                    }
                }
            }
        }

        if (showShoulderBadges) {
            SettingsShoulderCapBadge(
                label = "R1",
                enabled = canStepRight,
                accentColor = accentColor,
                onClick = {
                    if (canStepRight) onSelect(items[activeIdx + 1])
                }
            )
        }
    }
}

@Composable
private fun SettingsShoulderCapBadge(
    label: String,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.42f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (enabled) {
                        listOf(Color(0xFF202A3E), Color(0xFF0E1422))
                    } else {
                        listOf(SlateCard, Color(0xFF0A0F18))
                    }
                )
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    color = if (enabled) accentColor.copy(alpha = 0.58f) else HairlineBorder.copy(alpha = 0.4f)
                ),
                shape
            )
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = if (enabled) 0.30f else 0.10f), Color.Transparent)
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 1.dp.toPx())
                )
                val bevelH = 1.6.dp.toPx()
                drawRect(
                    color = Color.Black.copy(alpha = 0.50f),
                    topLeft = Offset(0f, size.height - bevelH),
                    size = Size(size.width, bevelH)
                )
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp
            ),
            color = if (enabled) accentColor else TextMuted,
            modifier = Modifier.padding(start = 7.dp, end = 7.dp, top = 4.dp, bottom = 5.dp)
        )
    }
}

/**
 * Unified console action button used across every Settings card and dialog.
 */
@Composable
fun SettingsActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: SettingsActionButtonStyle = SettingsActionButtonStyle.SECONDARY,
    enabled: Boolean = true,
    isSubFocused: Boolean = false,
    accentColor: Color = SettingsAccent
) {
    val shape = RoundedCornerShape(10.dp)
    val (bgColor, contentColor, restingBorder) = when (style) {
        SettingsActionButtonStyle.PRIMARY -> Triple(
            accentColor,
            ObsidianDeck,
            accentColor
        )
        SettingsActionButtonStyle.SECONDARY -> Triple(
            SlateElevated.copy(alpha = 0.85f),
            TextPrimary,
            HairlineBorder
        )
        SettingsActionButtonStyle.DANGER -> Triple(
            AlertCrimson.copy(alpha = 0.14f),
            AlertCrimson,
            AlertCrimson.copy(alpha = 0.50f)
        )
        SettingsActionButtonStyle.SUCCESS -> Triple(
            CloudEmerald.copy(alpha = 0.15f),
            CloudEmerald,
            CloudEmerald.copy(alpha = 0.55f)
        )
    }
    val borderColor = when {
        isSubFocused && style == SettingsActionButtonStyle.PRIMARY -> Color.White
        isSubFocused -> accentColor
        else -> restingBorder
    }
    val borderWidth = if (isSubFocused) 2.dp else 1.dp

    Surface(
        shape = shape,
        color = if (enabled) bgColor else SlateCard.copy(alpha = 0.55f),
        border = BorderStroke(
            width = borderWidth,
            color = if (enabled) borderColor else HairlineBorder.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .drawWithContent {
                drawContent()
                if (enabled) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (style == SettingsActionButtonStyle.PRIMARY) 0.36f else 0.18f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, 1.dp.toPx())
                    )
                }
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) contentColor else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SettingsStatusBadge(
    text: String,
    accent: Color = SettingsAccent,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SettingsFlatSwitchRow(
    rowId: String,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    switchTestTag: String? = null,
    enabled: Boolean = true,
    accentColor: Color = SettingsAccent,
    leadingContent: (@Composable RowScope.() -> Unit)? = null
) {
    val navigator = LocalSettingsNavigator.current
    SettingsRowContainer(rowId = rowId, modifier = modifier) { _, _, _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, role = Role.Switch) {
                    navigator?.focusRowById(rowId)
                    onCheckedChange(!checked)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (leadingContent != null) {
                leadingContent()
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (enabled) TextPrimary else TextMuted
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            SettingsToggleSwitch(
                checked = checked,
                onCheckedChange = { next ->
                    navigator?.focusRowById(rowId)
                    onCheckedChange(next)
                },
                enabled = enabled,
                accentColor = accentColor,
                modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
            )
        }
    }
}

@Composable
fun SettingsInlineFeedbackBanner(
    message: String?,
    modifier: Modifier = Modifier,
    accent: Color = SettingsAccent
) {
    if (message.isNullOrBlank()) return
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}
