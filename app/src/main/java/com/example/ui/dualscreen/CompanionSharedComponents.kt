package com.example.ui.dualscreen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.remote.RaAchievementItem
import com.example.system.VoiceSearchState
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper

/**
 * Shared atmospheric Obsidian glass tokens used across the Launcher Companion Deck and
 * the In-Game Companion Deck so every surface, rim, and pill matches KoreDS's console chrome.
 */
object CompanionGlassTokens {
    val CanvasTop = Color(0xFF0E131E)
    val CanvasBottom = Color(0xFF07090F)
    val DeepScrim = Color(0xFF06080D)
    val PanelTop = Color(0xFF141B2B)
    val PanelBottom = Color(0xFF0B0F18)
    val SheetTop = Color(0xFF121826)
    val SheetBottom = Color(0xFF0A0D14)
    val TrackBg = Color(0xFF171E2E)
    val SegmentedTrack = Color(0xFF0B0F19)
}

/**
 * Enforces strict touch-only interaction on the Companion Deck across Hardware Dual-Screen,
 * Split Dual-Screen, and Wide Side-Pane modes. Controller D-pad and thumbstick traversal
 * are completely blocked from entering this surface unless the user explicitly tapped
 * Companion Search to type via touch keyboard.
 */
@Composable
fun TouchOnlyCompanionSurface(
    modifier: Modifier = Modifier,
    allowImeFocus: Boolean = false,
    content: @Composable () -> Unit
) {
    val osAccent = LocalKoreOsTheme.current.accent
    Surface(
        modifier = modifier
            .fillMaxSize()
            .focusProperties {
                canFocus = allowImeFocus
                if (!allowImeFocus) {
                    onEnter = { cancelFocusChange() }
                }
            }
            .focusGroup()
            .testTag("bottom_companion_deck"),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    osAccent.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.04f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CompanionGlassTokens.CanvasTop,
                            CompanionGlassTokens.CanvasBottom
                        )
                    )
                )
        ) {
            content()
        }
    }
}

/**
 * Full-bleed atmospheric blurred artwork backdrop with radial console-accent tint and smooth
 * dark vignette scrims so translucent frosted glass cards remain ultra-legible while retaining
 * rich artwork ambiance.
 */
@Composable
fun BlurredArtworkBackdrop(
    artModel: String?,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (!artModel.isNullOrBlank()) {
            AsyncImage(
                model = artModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(24.dp)
                    .alpha(0.75f)
            )
            // Subtle top-start radial console-accent wash
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(0f, 0f),
                            radius = 780f
                        )
                    )
            )
            // Multi-stop dark vignette for crisp glass card readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to CompanionGlassTokens.CanvasBottom.copy(alpha = 0.44f),
                                0.48f to CompanionGlassTokens.CanvasBottom.copy(alpha = 0.78f),
                                1.0f to CompanionGlassTokens.DeepScrim.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF101624),
                                CompanionGlassTokens.CanvasBottom
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(0f, 0f),
                            radius = 680f
                        )
                    )
            )
        }
    }
}

/**
 * Translucent Obsidian Console Glass card with luminous vertical gradient hairline rim.
 */
@Composable
fun CompanionGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    frosted: Boolean = true,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 1.dp,
    borderAccentAlpha: Float = 0.28f,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(6.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (frosted) {
        Brush.verticalGradient(
            colors = listOf(
                CompanionGlassTokens.PanelTop.copy(alpha = 0.82f),
                CompanionGlassTokens.PanelBottom.copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                CompanionGlassTokens.SheetTop,
                CompanionGlassTokens.SheetBottom
            )
        )
    }
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = borderWidth,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f),
                    accentColor.copy(alpha = borderAccentAlpha),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        ),
        modifier = modifier
            .clip(shape)
            .background(bgBrush, shape)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
}

/**
 * Compact 30–32.dp pill control built on a non-interactive Surface + .clip().clickable()
 * so Material 3 does not inject hidden 48.dp touch-target margins into tight handheld chrome.
 */
@Composable
fun CompanionSlimPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    countBadge: Int? = null,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    containerColor: Color? = null,
    contentColor: Color? = null,
    height: Dp = 30.dp,
    touchOnly: Boolean = true,
    role: Role = Role.Button
) {
    val shape = CircleShape
    val bgColor by animateColorAsState(
        targetValue = when {
            containerColor != null -> containerColor
            selected -> accentColor.copy(alpha = 0.20f)
            else -> CompanionGlassTokens.PanelTop.copy(alpha = 0.78f)
        },
        animationSpec = tween(140),
        label = "companion_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.06f)
            selected -> accentColor.copy(alpha = 0.85f)
            else -> Color.White.copy(alpha = 0.13f)
        },
        animationSpec = tween(140),
        label = "companion_pill_border"
    )
    val fgColor = when {
        !enabled -> TextMuted
        contentColor != null -> contentColor
        selected -> accentColor
        else -> TextPrimary
    }
    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (selected) 1.25.dp else 1.dp, borderColor),
        modifier = modifier
            .height(height)
            .clip(shape)
            .then(if (role == Role.Tab) Modifier.semantics { this.selected = selected } else Modifier)
            .then(if (touchOnly) Modifier.focusProperties { canFocus = false } else Modifier)
            .clickable(enabled = enabled, role = role, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 11.sp
                ),
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (countBadge != null && countBadge > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (selected) accentColor else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Compact circular icon-only pill button (28–32.dp) without Material 3's 48.dp IconButton bloat.
 */
@Composable
fun CompanionIconPillButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    iconSize: Dp = 16.dp,
    tint: Color = TextSecondary,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    selected: Boolean = false,
    enabled: Boolean = true,
    touchOnly: Boolean = true
) {
    val bgColor = if (selected) accentColor.copy(alpha = 0.22f) else CompanionGlassTokens.PanelTop.copy(alpha = 0.78f)
    val borderColor = if (selected) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f)
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(if (touchOnly) Modifier.focusProperties { canFocus = false } else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) (if (selected) accentColor else tint) else TextMuted,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Unified 32.dp frosted capsule segmented control for filter tabs and mode switchers.
 */
@Composable
fun <T> CompanionSegmentedBar(
    items: List<T>,
    selectedItem: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    countFor: ((T) -> Int?)? = null,
    testTagFor: ((T) -> String)? = null,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    selectedAccentFor: ((T) -> Color)? = null,
    height: Dp = 32.dp,
    scrollable: Boolean = false
) {
    val shape = CircleShape
    val rowModifier = if (scrollable) {
        Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 3.dp, vertical = 3.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 3.dp, vertical = 3.dp)
    }
    Surface(
        shape = shape,
        color = CompanionGlassTokens.SegmentedTrack.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = modifier.height(height)
    ) {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items.forEach { item ->
                val isSelected = item == selectedItem
                val itemAccent = selectedAccentFor?.invoke(item) ?: accentColor
                val bg by animateColorAsState(
                    targetValue = if (isSelected) itemAccent.copy(alpha = 0.22f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "seg_item_bg"
                )
                val border by animateColorAsState(
                    targetValue = if (isSelected) itemAccent.copy(alpha = 0.72f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "seg_item_border"
                )
                val itemTag = testTagFor?.invoke(item)
                val count = countFor?.invoke(item)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .then(if (scrollable) Modifier else Modifier.weight(1f))
                        .fillMaxHeight()
                        .clip(shape)
                        .background(bg, shape)
                        .semantics { selected = isSelected }
                        .focusProperties { canFocus = false }
                        .clickable(role = Role.Tab) { onSelect(item) }
                        .then(if (itemTag != null) Modifier.testTag(itemTag) else Modifier)
                ) {
                    Surface(
                        shape = shape,
                        color = Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, border) else null,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (scrollable) 10.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = labelFor(item),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = if (isSelected) itemAccent else TextSecondary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (count != null && count > 0) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isSelected) itemAccent else TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Rounded glowing capsule progress meter inspired by QuickSettingsBladeOverlay's BladeCapsuleSlider.
 */
@Composable
fun CompanionCapsuleProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    trackColor: Color = CompanionGlassTokens.TrackBg,
    height: Dp = 7.dp
) {
    val clamped by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "companion_capsule_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.68f),
                                accentColor
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = (height * 0.2f).coerceAtLeast(1.dp))
                        .size((height * 0.6f).coerceAtLeast(2.dp))
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.85f))
                )
            }
        }
    }
}

/**
 * Compact frosted telemetry metric tile with uppercase label and tabular bold value.
 */
@Composable
fun CompanionMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    sublabel: String? = null,
    shape: Shape = RoundedCornerShape(11.dp)
) {
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.12f),
                    accent.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.04f)
                )
            )
        ),
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        CompanionGlassTokens.PanelTop.copy(alpha = 0.78f),
                        CompanionGlassTokens.PanelBottom.copy(alpha = 0.88f)
                    )
                ),
                shape
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.90f),
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!sublabel.isNullOrBlank()) {
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Crisp 10.sp bold uppercase section label with optional icon and trailing slot.
 */
@Composable
fun CompanionSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = LocalKoreOsTheme.current.accent,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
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
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.75.sp
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Subtle bottom fade hint for touch-scrollable companion panes.
 */
@Composable
fun BottomScrollFade(
    modifier: Modifier = Modifier,
    scrimColor: Color = CompanionGlassTokens.CanvasBottom
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, scrimColor.copy(alpha = 0.90f))
                )
            )
    )
}

/**
 * Generous 48.dp+ thumb-zone primary pill button for the touch-only Companion Deck.
 * Strictly non-focusable by controller D-pad; triggers subtle touch haptics synced to settings.
 */
@Composable
fun CompanionThumbPillButton(
    text: String,
    icon: ImageVector,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    val context = LocalContext.current
    Button(
        onClick = {
            HapticHelper.performFocusTick(context, hapticsEnabled)
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .focusProperties { canFocus = false }
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CompanionThumbTonalPill(
    text: String,
    icon: ImageVector,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    FilledTonalButton(
        onClick = {
            HapticHelper.performFocusTick(context, hapticsEnabled)
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .focusProperties { canFocus = false }
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CompanionThumbOutlinePill(
    text: String,
    icon: ImageVector,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentBorder: Color = MaterialTheme.colorScheme.outline,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            HapticHelper.performFocusTick(context, hapticsEnabled)
            onClick()
        },
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(1.dp, accentBorder),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .focusProperties { canFocus = false }
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Touch-only Search + Voice Mic bar that lives exclusively on the Companion Deck in Dual Mode.
 * When idle, renders as a non-focusable touch pill so controller D-pad can NEVER land inside it.
 * Tapping with a finger opens the keyboard; pressing Done or Clear immediately collapses
 * input and hands focus right back to the Main App Shell.
 */
@Composable
fun CompanionTouchSearchBar(
    searchQuery: String,
    isEditing: Boolean,
    voiceSearchState: VoiceSearchState,
    hapticsEnabled: Boolean,
    placeholderText: String,
    onStartEditing: () -> Unit,
    onFinishEditing: () -> Unit,
    onQueryChange: (String) -> Unit,
    onVoiceSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val inputFocusRequester = remember { FocusRequester() }
    val isListening = voiceSearchState is VoiceSearchState.Listening

    if (isEditing) {
        LaunchedEffect(Unit) {
            runCatching { inputFocusRequester.requestFocus() }
            keyboardController?.show()
        }
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = placeholderText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            if (searchQuery.isNotEmpty()) {
                                onQueryChange("")
                            } else {
                                keyboardController?.hide()
                                focusManager.clearFocus(force = true)
                                onFinishEditing()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close search"
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                        onFinishEditing()
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(inputFocusRequester)
                    .testTag("companion_search_input")
            )
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onStartEditing()
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (searchQuery.isNotBlank()) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .focusProperties { canFocus = false }
                    .testTag("companion_search_trigger")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = if (searchQuery.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = searchQuery.ifBlank { placeholderText },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (searchQuery.isNotBlank()) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotBlank()) {
                        IconButton(
                            onClick = {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                onQueryChange("")
                            },
                            modifier = Modifier.focusProperties { canFocus = false }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onVoiceSearchClick()
                },
                shape = CircleShape,
                color = if (isListening) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    1.dp,
                    if (isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .size(48.dp)
                    .focusProperties { canFocus = false }
                    .testTag("companion_voice_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = stringResource(R.string.voice_search_cd),
                        tint = if (isListening) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Clean, zero-focus-ring achievement row shared by both the Local Game Companion
 * and the RetroAchievements Trophy Showcase Companion.
 */
@Composable
fun CompactAchievementRow(
    ach: RaAchievementItem,
    modifier: Modifier = Modifier
) {
    val badgeColor = when {
        ach.unlockedHardcore -> HardcoreGold
        ach.unlockedSoftcore -> SoftcoreSky
        else -> TextSecondary
    }
    val isUnlocked = ach.unlockedHardcore || ach.unlockedSoftcore
    val borderColor = when {
        ach.unlockedHardcore -> HardcoreGold.copy(alpha = 0.45f)
        ach.unlockedSoftcore -> SoftcoreSky.copy(alpha = 0.38f)
        else -> Color.White.copy(alpha = 0.08f)
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0E1422).copy(alpha = if (isUnlocked) 0.88f else 0.78f),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = CompanionGlassTokens.CanvasBottom,
                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.8f)),
                modifier = Modifier.size(32.dp)
            ) {
                AsyncImage(
                    model = ach.badgeUrl,
                    contentDescription = ach.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ach.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = if (ach.unlockedHardcore) HardcoreGold else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ach.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = badgeColor.copy(alpha = 0.14f),
                shape = CircleShape,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.42f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (!isUnlocked) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                    Text(
                        text = "${ach.points}p",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = badgeColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

