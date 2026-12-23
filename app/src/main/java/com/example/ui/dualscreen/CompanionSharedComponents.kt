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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.components.ConsoleLiveCanvasLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.RaAchievementItem
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KoreHardwareShapes
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.SpaceGroteskDisplayFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import coil.request.ImageRequest

/**
 * Shared Matte Anodized Carbon tokens used across the Launcher Companion Deck and
 * the In-Game Companion Deck so Screen 2 feels like a unified tactile 3DS/PS5 console desk.
 */
object CompanionGlassTokens {
    val CanvasTop = Color(0xFF0B0D12)
    val CanvasBottom = Color(0xFF050608)
    val DeepScrim = Color(0xFF030406)
    val PanelTop = Color(0xFF14171F)
    val PanelBottom = Color(0xFF0C0E13)
    val SheetTop = Color(0xFF151821)
    val SheetBottom = Color(0xFF0B0D12)
    val TrackBg = Color(0xFF0A0C10)
    val SegmentedTrack = Color(0xFF07080B)
}

/**
 * Non-stacking CompositionLocal guard preventing nested companion previews or overlays from
 * multiplying fontScale twice.
 */
private val LocalCompanionTextScaleApplied = androidx.compose.runtime.compositionLocalOf { false }

/**
 * Scales typography uniformly across the Companion Deck and In-Game Companion surfaces for
 * comfortable handheld viewing (~24% larger by default), guarded so nested surfaces never
 * double-scale.
 */
@Composable
fun ProvideCompanionTextScale(
    scaleMultiplier: Float = 1.24f,
    content: @Composable () -> Unit
) {
    val alreadyApplied = LocalCompanionTextScaleApplied.current
    if (alreadyApplied) {
        content()
        return
    }
    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = remember(currentDensity, scaleMultiplier) {
        androidx.compose.ui.unit.Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * scaleMultiplier
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides scaledDensity,
        LocalCompanionTextScaleApplied provides true,
        content = content
    )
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
                .drawWithContent {
                    drawContent()
                    // Delicate hinge-edge light continuity hairline along top edge
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                osAccent.copy(alpha = 0.36f),
                                Color.White.copy(alpha = 0.24f),
                                osAccent.copy(alpha = 0.36f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, 1.dp.toPx())
                    )
                }
        ) {
            ProvideCompanionTextScale {
                content()
            }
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
    val osTheme = LocalKoreOsTheme.current
    Box(modifier = modifier.fillMaxSize()) {
        // Synchronized living console canvas matching Screen 1
        ConsoleLiveCanvasLayer(
            backdropStyle = osTheme.backdropStyle,
            tintColor = accentColor,
            reduceMotion = osTheme.reduceMotion,
            modifier = Modifier.fillMaxSize()
        )
        if (!artModel.isNullOrBlank()) {
            val context = LocalContext.current
            val backdropRequest = remember(artModel) {
                ImageRequest.Builder(context)
                    .data(artModel)
                    .size(240, 240)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = backdropRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(22.dp)
                    .alpha(0.68f)
            )
            // Vivid top-start radial console-accent wash
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(0f, 0f),
                            radius = 780f
                        )
                    )
            )
            // Lighter multi-stop dark vignette matching Screen 1 vivid box-art bloom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to CompanionGlassTokens.CanvasBottom.copy(alpha = 0.28f),
                                0.48f to CompanionGlassTokens.CanvasBottom.copy(alpha = 0.58f),
                                1.0f to CompanionGlassTokens.DeepScrim.copy(alpha = 0.86f)
                            )
                        )
                    )
            )
        } else {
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
 * Matte Anodized Carbon card with chamfered hardware cut and luminous gradient rim.
 */
@Composable
fun CompanionGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    frosted: Boolean = true,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 1.dp,
    borderAccentAlpha: Float = 0.28f,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(5.dp),
    shape: Shape = KoreHardwareShapes.Panel,
    content: @Composable ColumnScope.() -> Unit
) {
    @Suppress("UNUSED_EXPRESSION")
    cornerRadius
    val bgBrush = if (frosted) {
        Brush.verticalGradient(
            colors = listOf(
                CompanionGlassTokens.PanelTop.copy(alpha = 0.86f),
                CompanionGlassTokens.PanelBottom.copy(alpha = 0.94f)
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
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, 1.dp.toPx())
                )
            }
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
}

/**
 * Compact 30–32.dp chamfered hardware key control built on a non-interactive Surface + .clip().clickable()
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
    val shape = KoreHardwareShapes.Button
    val bgColor by animateColorAsState(
        targetValue = when {
            containerColor != null -> containerColor
            selected -> accentColor.copy(alpha = 0.20f)
            else -> CompanionGlassTokens.PanelTop.copy(alpha = 0.84f)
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
                    fontFamily = if (selected) SpaceGroteskDisplayFamily else MaterialTheme.typography.labelSmall.fontFamily,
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
                        .clip(KoreHardwareShapes.Tag)
                        .background(if (selected) accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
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
 * Compact chamfered icon-only key button (28–32.dp) without Material 3's 48.dp IconButton bloat.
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
    val keyShape = KoreHardwareShapes.Keycap
    val bgColor = if (selected) accentColor.copy(alpha = 0.22f) else CompanionGlassTokens.PanelTop.copy(alpha = 0.84f)
    val borderColor = if (selected) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.12f)
    Surface(
        shape = keyShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(size)
            .clip(keyShape)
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
 * Unified 32.dp chamfered segmented control for filter tabs and mode switchers.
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
    val shape = KoreHardwareShapes.Button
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
        color = CompanionGlassTokens.SegmentedTrack.copy(alpha = 0.90f),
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
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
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
 * Sharp chamfered progress laser meter matching the primary OS progress style.
 */
@Composable
fun CompanionCapsuleProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    trackColor: Color = CompanionGlassTokens.TrackBg,
    height: Dp = 7.dp
) {
    val barShape = KoreHardwareShapes.Tag
    val clamped by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "companion_capsule_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(barShape)
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(barShape)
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
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.85f))
                )
            }
        }
    }
}

/**
 * Compact carbon telemetry metric tile with uppercase monospace label and tabular bold value.
 */
@Composable
fun CompanionMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    sublabel: String? = null,
    shape: Shape = KoreHardwareShapes.Button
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
                        fontSize = 11.sp,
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
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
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
                    fontSize = 11.5.sp,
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
                val context = LocalContext.current
                val badgeRequest = remember(ach.badgeUrl) {
                    ImageRequest.Builder(context)
                        .data(ach.badgeUrl)
                        .size(128, 128)
                        .crossfade(120)
                        .build()
                }
                AsyncImage(
                    model = badgeRequest,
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
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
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
                            fontSize = 11.5.sp,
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

