package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.OutfitDisplayFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Shared Obsidian Console Glass tokens unifying Primary Shell screens, Floating Modals,
 * Quick Settings Blade, and Companion Deck into one cohesive handheld OS language.
 */
object KoreConsoleTokens {
    val CanvasTop = Color(0xFF0E131E)
    val CanvasBottom = Color(0xFF07090F)
    val DeepScrim = Color(0xFF06080D)
    val GlassTop = Color(0xFF141B2B)
    val GlassBottom = Color(0xFF0B0F18)
    val ModalTop = Color(0xFF121826)
    val ModalBottom = Color(0xFF0A0D14)
    val TrackBg = Color(0xFF171E2E)
    val SegmentedTrack = Color(0xFF0B0F19)
}

/**
 * Luminous animated OS-accent focus halo with optional gentle spring lift, breathing glow,
 * and diagonal highlight sweep shimmer. Reads infinite animation states strictly in the draw
 * phase so composition stays cold and respects [reduceMotion] via [LocalKoreOsTheme].
 */
fun Modifier.koreConsoleFocusHalo(
    focused: Boolean,
    shape: Shape = RoundedCornerShape(14.dp),
    accentColor: Color? = null,
    borderWidth: Dp = 2.2.dp,
    focusedScale: Float = 1.032f,
    restingBorderColor: Color = Color.White.copy(alpha = 0.10f),
    restingBorderWidth: Dp = 1.dp,
    enableShimmer: Boolean = true
): Modifier = composed {
    val osTheme = LocalKoreOsTheme.current
    val resolvedAccent = accentColor ?: osTheme.accent
    val reduceMotion = osTheme.reduceMotion

    val targetScale = if (focused && !reduceMotion) focusedScale else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "kore_focus_scale"
    )

    val breathingAlphaState: State<Float>? = if (focused && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "kore_focus_breath")
        transition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "kore_focus_alpha"
        )
    } else {
        null
    }

    val shimmerProgressState: State<Float>? = if (focused && enableShimmer && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "kore_focus_shimmer")
        transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "kore_focus_shimmer_x"
        )
    } else {
        null
    }

    this
        .zIndex(if (focused) 1f else 0f)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (!focused) {
                Modifier.border(
                    width = restingBorderWidth,
                    color = restingBorderColor,
                    shape = shape
                )
            } else {
                Modifier.drawWithContent {
                    drawContent()
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val shimmerProgress = shimmerProgressState?.value
                    if (shimmerProgress != null) {
                        val bandWidth = size.width * 0.28f
                        val startX = shimmerProgress * size.width
                        val clipPath = Path().apply { addOutline(outline) }
                        clipPath(clipPath) {
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        resolvedAccent.copy(alpha = 0.14f),
                                        Color.White.copy(alpha = 0.16f),
                                        resolvedAccent.copy(alpha = 0.08f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX - bandWidth, 0f),
                                    end = Offset(startX + bandWidth, size.height)
                                )
                            )
                        }
                    }
                    val strokeWidthPx = borderWidth.toPx()
                    val halfStroke = strokeWidthPx / 2f
                    val strokeAlpha = breathingAlphaState?.value ?: 1f
                    inset(halfStroke, halfStroke, halfStroke, halfStroke) {
                        drawOutline(
                            outline = shape.createOutline(size, layoutDirection, this),
                            color = resolvedAccent.copy(alpha = strokeAlpha),
                            style = Stroke(width = strokeWidthPx)
                        )
                    }
                }
            }
        )
}

/**
 * Full-bleed live atmospheric backdrop for the handheld OS shell. Cross-fades smoothly between
 * blurred artwork and an Obsidian + radial OS-accent glow fallback.
 */
@Composable
fun KoreAtmosphericBackdrop(
    artModel: String?,
    modifier: Modifier = Modifier,
    tintColor: Color? = null,
    enabled: Boolean = LocalKoreOsTheme.current.atmosphericBackdrop,
    reduceMotion: Boolean = LocalKoreOsTheme.current.reduceMotion
) {
    val resolvedTint = tintColor ?: LocalKoreOsTheme.current.accent
    val effectiveArt = if (enabled) artModel?.takeIf { it.isNotBlank() } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        KoreConsoleTokens.CanvasTop,
                        KoreConsoleTokens.CanvasBottom
                    )
                )
            )
    ) {
        if (reduceMotion) {
            AtmosphericBackdropLayer(
                artModel = effectiveArt,
                tintColor = resolvedTint
            )
        } else {
            AnimatedContent(
                targetState = effectiveArt to resolvedTint,
                transitionSpec = {
                    fadeIn(tween(360)) togetherWith fadeOut(tween(280))
                },
                label = "kore_atmospheric_backdrop"
            ) { (art, tint) ->
                AtmosphericBackdropLayer(
                    artModel = art,
                    tintColor = tint
                )
            }
        }
    }
}

@Composable
private fun AtmosphericBackdropLayer(
    artModel: String?,
    tintColor: Color
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (!artModel.isNullOrBlank()) {
            AsyncImage(
                model = artModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(26.dp)
                    .alpha(0.58f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                tintColor.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(120f, 60f),
                            radius = 960f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.52f),
                                0.50f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.82f),
                                1.0f to KoreConsoleTokens.DeepScrim.copy(alpha = 0.96f)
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
                                tintColor.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(120f, 40f),
                            radius = 840f
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                KoreConsoleTokens.CanvasTop.copy(alpha = 0.60f),
                                KoreConsoleTokens.CanvasBottom
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Translucent Obsidian Console Glass card with a luminous vertical hairline rim.
 */
@Composable
fun KoreConsoleGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    frosted: Boolean = true,
    cornerRadius: Dp = 14.dp,
    borderWidth: Dp = 1.dp,
    borderAccentAlpha: Float = 0.28f,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (frosted) {
        Brush.verticalGradient(
            colors = listOf(
                KoreConsoleTokens.GlassTop.copy(alpha = 0.82f),
                KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                KoreConsoleTokens.ModalTop,
                KoreConsoleTokens.ModalBottom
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
                    resolvedAccent.copy(alpha = borderAccentAlpha),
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
 * Compact 30–32.dp translucent pill control built on non-interactive Surface + .clip().clickable()
 * so Material 3 does not inject hidden 48.dp touch-target margins into tight handheld chrome.
 */
@Composable
fun KoreConsolePill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    countBadge: Int? = null,
    accentColor: Color? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
    height: Dp = 30.dp,
    role: Role = Role.Button
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val shape = CircleShape
    val bgColor by animateColorAsState(
        targetValue = when {
            containerColor != null -> containerColor
            selected -> resolvedAccent.copy(alpha = 0.20f)
            else -> KoreConsoleTokens.GlassTop.copy(alpha = 0.78f)
        },
        animationSpec = tween(140),
        label = "kore_pill_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.06f)
            selected -> resolvedAccent.copy(alpha = 0.85f)
            else -> Color.White.copy(alpha = 0.13f)
        },
        animationSpec = tween(140),
        label = "kore_pill_border"
    )
    val fgColor = when {
        !enabled -> TextMuted
        contentColor != null -> contentColor
        selected -> resolvedAccent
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
                        .background(
                            if (selected) resolvedAccent.copy(alpha = 0.25f)
                            else Color.White.copy(alpha = 0.10f)
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (selected) resolvedAccent else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Compact circular glass icon button (28–34.dp) without Material 3's 48.dp IconButton bloat.
 */
@Composable
fun KoreConsoleIconPill(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 16.dp,
    tint: Color = TextSecondary,
    accentColor: Color? = null,
    selected: Boolean = false,
    enabled: Boolean = true
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val bgColor = if (selected) {
        resolvedAccent.copy(alpha = 0.22f)
    } else {
        KoreConsoleTokens.GlassTop.copy(alpha = 0.78f)
    }
    val borderColor = if (selected) {
        resolvedAccent.copy(alpha = 0.85f)
    } else {
        Color.White.copy(alpha = 0.12f)
    }
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) (if (selected) resolvedAccent else tint) else TextMuted,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Unified 32.dp frosted capsule segmented control for filter tabs and mode switchers.
 */
@Composable
fun <T> KoreConsoleSegmentedBar(
    items: List<T>,
    selectedItem: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    countFor: ((T) -> Int?)? = null,
    testTagFor: ((T) -> String)? = null,
    accentColor: Color? = null,
    height: Dp = 32.dp,
    scrollable: Boolean = false
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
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
        color = KoreConsoleTokens.SegmentedTrack.copy(alpha = 0.86f),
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
                val bg by animateColorAsState(
                    targetValue = if (isSelected) resolvedAccent.copy(alpha = 0.22f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "kore_seg_bg"
                )
                val border by animateColorAsState(
                    targetValue = if (isSelected) resolvedAccent.copy(alpha = 0.72f) else Color.Transparent,
                    animationSpec = tween(140),
                    label = "kore_seg_border"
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
                                color = if (isSelected) resolvedAccent else TextSecondary,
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
                                    color = if (isSelected) resolvedAccent else TextMuted,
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
 * Rounded glowing capsule progress meter shared across Downloads, Cloud, Trophies, and Updates.
 */
@Composable
fun KoreConsoleProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    trackColor: Color = KoreConsoleTokens.TrackBg,
    height: Dp = 7.dp
) {
    val resolvedAccent = accentColor ?: LocalKoreOsTheme.current.accent
    val clamped by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "kore_console_progress"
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
                                resolvedAccent.copy(alpha = 0.68f),
                                resolvedAccent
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
 * Brief (~800ms) non-blocking cold-launch emblem reveal. Always touch-pass-through and
 * immediately skipped when [reduceMotion] is enabled.
 */
@Composable
fun KoreConsoleBootOverlay(
    visible: Boolean,
    accent: Color = LocalKoreOsTheme.current.accent,
    reduceMotion: Boolean = LocalKoreOsTheme.current.reduceMotion,
    onFinished: () -> Unit
) {
    val lineProgress = remember { Animatable(0f) }

    LaunchedEffect(visible, reduceMotion) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion) {
            onFinished()
            return@LaunchedEffect
        }
        lineProgress.snapTo(0f)
        lineProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
        )
        delay(260L)
        onFinished()
    }

    if (reduceMotion) return

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(220))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            KoreConsoleTokens.DeepScrim.copy(alpha = 0.94f),
                            KoreConsoleTokens.CanvasBottom.copy(alpha = 0.98f)
                        ),
                        radius = 780f
                    )
                )
                .testTag("kore_console_boot_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = "KoreDS",
                        fontFamily = OutfitDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        letterSpacing = 1.4.sp,
                        color = TextPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(lineProgress.value.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.45f),
                                        accent,
                                        Color.White.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Bare horizontal percentage-fill battery icon with terminal nub and hollow empty portion
 * matching the exact battery percentage (zero surrounding pill wrapper).
 */
@Composable
fun KorePercentageBatteryIcon(
    percent: Int,
    isCharging: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    width: Dp = 24.dp,
    height: Dp = 13.dp
) {
    val fraction = (percent.coerceIn(0, 100) / 100f)
    androidx.compose.foundation.Canvas(modifier = modifier.size(width = width, height = height)) {
        val strokePx = 1.4.dp.toPx()
        val nubWidth = 2.dp.toPx()
        val nubGap = 1.dp.toPx()
        val bodyWidth = (size.width - nubWidth - nubGap).coerceAtLeast(6f)
        val bodyHeight = size.height
        val corner = 2.8.dp.toPx()

        // Outer battery shell outline
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
            size = androidx.compose.ui.geometry.Size(
                (bodyWidth - strokePx).coerceAtLeast(2f),
                (bodyHeight - strokePx).coerceAtLeast(2f)
            ),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
        )

        // Right terminal cap nub
        val nubHeight = bodyHeight * 0.44f
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyWidth + nubGap, (bodyHeight - nubHeight) * 0.5f),
            size = androidx.compose.ui.geometry.Size(nubWidth, nubHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )

        // Inner percentage fill (empty portion stays hollow/transparent)
        val inset = strokePx + 1.4.dp.toPx()
        val maxFillW = (bodyWidth - inset * 2f).coerceAtLeast(0f)
        val fillH = (bodyHeight - inset * 2f).coerceAtLeast(0f)
        val fillW = maxFillW * fraction
        if (fillW > 0.6f && fillH > 0.6f) {
            val fillCorner = (corner - inset * 0.5f).coerceAtLeast(1.dp.toPx())
            drawRoundRect(
                color = tint,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(fillW, fillH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(fillCorner, fillCorner)
            )
        }

        // Subtle high-contrast lightning bolt when charging
        if (isCharging) {
            val cx = bodyWidth * 0.5f
            val cy = bodyHeight * 0.5f
            val bolt = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx + 0.8.dp.toPx(), cy - 4.0.dp.toPx())
                lineTo(cx - 2.2.dp.toPx(), cy + 0.4.dp.toPx())
                lineTo(cx + 0.1.dp.toPx(), cy + 0.4.dp.toPx())
                lineTo(cx - 0.8.dp.toPx(), cy + 4.0.dp.toPx())
                lineTo(cx + 2.2.dp.toPx(), cy - 0.4.dp.toPx())
                lineTo(cx - 0.1.dp.toPx(), cy - 0.4.dp.toPx())
                close()
            }
            drawPath(bolt, color = Color(0xFF06080D))
            drawPath(
                bolt,
                color = Color.White,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.6.dp.toPx())
            )
        }
    }
}
