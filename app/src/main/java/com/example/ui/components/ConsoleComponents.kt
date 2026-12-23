package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StayPrimaryPortrait
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.tween
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.util.KoreFormatters
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.feature.library.ConsoleFolderItem
import com.example.model.ConsoleCatalog
import com.example.model.ConsoleSystem
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TightSnapSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 1500f
)

fun iconForConsole(slug: String): ImageVector = when (slug) {
    "nds", "3ds" -> Icons.Default.StayPrimaryPortrait
    "gba", "gbc", "gb", "psp" -> Icons.Default.Gamepad
    "psx", "ps2", "gc", "wii", "dc", "saturn" -> Icons.Default.Album
    "android" -> Icons.Default.Android
    "arcade" -> Icons.Default.SmartDisplay
    else -> Icons.Default.SportsEsports
}

fun formatBytes(bytes: Long): String = KoreFormatters.formatBytes(bytes, zeroPlaceholder = "—")

fun formatLastPlayed(timestamp: Long?): String {
    if (timestamp == null || timestamp <= 0L) return "Never played"
    val fmt = SimpleDateFormat("MMM d • HH:mm", Locale.US)
    return fmt.format(Date(timestamp))
}

@Composable
fun ConsoleFolderCard(
    item: ConsoleFolderItem,
    isHighlighted: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    uiSoundsEnabled: Boolean = true,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    cardHeight: Dp = 142.dp
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = isFocused || isHighlighted
    val cardShape = MaterialTheme.shapes.medium
    val accent = consoleAccentColor(item.system.accentColorHex)
    val coverRequest = remember(item.customCoverUri) {
        item.customCoverUri?.takeIf { it.isNotBlank() }?.let { uri ->
            ImageRequest.Builder(context)
                .data(uri)
                .size(520, 320)
                .crossfade(120)
                .build()
        }
    }

    Card(
        modifier = modifier
            .graphicsLayer {
                val pressedScale = if (isPressed) 0.97f else 1f
                scaleX = pressedScale
                scaleY = pressedScale
            }
            .koreConsoleFocusHalo(
                focused = active,
                shape = cardShape,
                focusedScale = 1.032f,
                restingBorderColor = Color.White.copy(alpha = 0.12f)
            )
            .testTag("console_card_${item.system.slug}")
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                    onFocused()
                }
            }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) {
                HapticHelper.performConfirmClick(context, hapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                onFocused()
                onClick()
            },
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = KoreConsoleTokens.GlassTop.copy(alpha = 0.80f)
        ),
        border = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
        ) {
            if (coverRequest != null) {
                AsyncImage(
                    model = coverRequest,
                    contentDescription = item.system.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(AmoledBlack.copy(alpha = 0.25f), AmoledBlack.copy(alpha = 0.92f))
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.26f),
                                    ObsidianDeck
                                )
                            )
                        )
                )
            }

            val isCompactCard = cardHeight < 118.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isCompactCard) 10.dp else 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = iconForConsole(item.system.slug),
                                contentDescription = item.system.shortBadge,
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = item.system.shortBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = if (item.gameCount > 0) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${item.gameCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.gameCount > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Column {
                    val subtitleLabel = when {
                        item.system.isDualScreenNative -> "2X SCREEN • ${item.system.manufacturer.uppercase(Locale.US)}"
                        item.system.isVirtualAndroid -> "ANDROID APPS"
                        else -> item.system.manufacturer.uppercase(Locale.US)
                    }
                    Text(
                        text = subtitleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.system.isDualScreenNative) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.system.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = if (cardHeight < 112.dp) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GamePosterCard(
    game: GameEntity,
    consoleSystem: ConsoleSystem?,
    isHighlighted: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    uiSoundsEnabled: Boolean = true,
    pureArtMode: Boolean = false,
    cardHeight: Dp? = null,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = isFocused || isHighlighted
    val cardShape = MaterialTheme.shapes.medium
    val accent = consoleAccentColor(consoleSystem?.accentColorHex ?: 0xFF00E5FF)
    val coverModel = game.boxartUrl ?: game.titleScreenUrl
    val renderPureArtOnly = pureArtMode && !coverModel.isNullOrBlank()
    val posterRequest = remember(coverModel) {
        coverModel?.takeIf { it.isNotBlank() }?.let { uri ->
            ImageRequest.Builder(context)
                .data(uri)
                .size(420, 560)
                .crossfade(120)
                .build()
        }
    }

    Card(
        modifier = modifier
            .then(if (cardHeight != null) Modifier.fillMaxWidth().height(cardHeight) else Modifier)
            .graphicsLayer {
                val pressedScale = if (isPressed) 0.97f else 1f
                scaleX = pressedScale
                scaleY = pressedScale
            }
            .koreConsoleFocusHalo(
                focused = active,
                shape = cardShape,
                focusedScale = 1.03f,
                restingBorderColor = Color.White.copy(alpha = 0.12f)
            )
            .testTag("game_card_${game.id.hashCode()}")
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                    onFocused()
                }
            }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) {
                onClick()
            },
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = KoreConsoleTokens.GlassTop.copy(alpha = 0.80f)),
        border = null
    ) {
        Column(modifier = if (cardHeight != null) Modifier.fillMaxSize() else Modifier) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (cardHeight != null) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.aspectRatio((consoleSystem?.posterAspectRatio ?: 1f).coerceIn(0.68f, 1.15f))
                        }
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.22f), ObsidianDeck)
                        )
                    )
            ) {
                if (posterRequest != null) {
                    AsyncImage(
                        model = posterRequest,
                        contentDescription = game.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = iconForConsole(game.consoleSlug),
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.85f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (pureArtMode) game.displayTitle else game.consoleSlug.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pureArtMode) MaterialTheme.colorScheme.onBackground else accent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Compact corner status badges (shown in ALL modes: Single-Screen + Dual-Screen Pure Art)
                val showTopLeftBadges = game.isFavorite ||
                    game.hasManualEmulatorOverride ||
                    game.isMultiDisc ||
                    game.isHidden
                if (showTopLeftBadges) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (game.isFavorite) {
                            CornerBadgePill(
                                icon = Icons.Default.Star,
                                contentDescription = "Favorite",
                                tint = HardcoreGold
                            )
                        }
                        if (game.hasManualEmulatorOverride) {
                            CornerBadgePill(
                                icon = Icons.Default.Tune,
                                contentDescription = "Custom Emulator Override",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (game.isMultiDisc) {
                            CornerBadgePill(
                                icon = Icons.Default.Album,
                                contentDescription = "Multi-Disc Playlist",
                                tint = SoftcoreSky
                            )
                        }
                        if (game.isHidden) {
                            CornerBadgePill(
                                icon = Icons.Default.VisibilityOff,
                                contentDescription = "Hidden Game",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // RetroAchievements Mini Badge (shown in Single-Screen mode; offloaded to Companion in Dual Mode)
                if (!renderPureArtOnly && game.raTotalAchievements > 0) {
                    Surface(
                        color = AmoledBlack.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(bottomStart = 10.dp),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Achievements",
                                tint = if (game.raUnlockedHardcore > 0) HardcoreGold else SoftcoreSky,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${maxOf(game.raUnlockedHardcore, game.raUnlockedSoftcore)}/${game.raTotalAchievements}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            if (!renderPureArtOnly) {
                val compactFooter = cardHeight != null && cardHeight < 155.dp
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (compactFooter) 7.dp else 10.dp,
                            vertical = if (compactFooter) 4.dp else 9.dp
                        )
                ) {
                    Text(
                        text = game.displayTitle,
                        style = if (compactFooter) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = if (compactFooter) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compactFooter) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val playTimeLabel = com.example.system.PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs)
                            val subtitleStat = when {
                                playTimeLabel.isNotBlank() && game.launchCount > 0 -> "$playTimeLabel • ${game.launchCount}x"
                                playTimeLabel.isNotBlank() -> playTimeLabel
                                game.launchCount > 0 -> "${game.launchCount}x played"
                                else -> formatBytes(game.fileSizeBytes)
                            }
                            Text(
                                text = subtitleStat,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (game.launchCount > 0 || playTimeLabel.isNotBlank()) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = game.consoleSlug.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerBadgePill(
    icon: ImageVector,
    contentDescription: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = AmoledBlack.copy(alpha = 0.82f),
        shape = CircleShape,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.65f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .padding(4.dp)
                .size(12.dp)
        )
    }
}

val CornerPromptTargetAlphaKey = SemanticsPropertyKey<Float>("CornerPromptTargetAlpha")

private val LeftCornerKeyLabels = setOf("L2/R2", "LT/RT", "SELECT", "START", "L1/R1", "LB/RB")

/**
 * Slim (28.dp) translucent frosted bottom console prompt bar.
 *
 * - Always visible in Controller mode; automatically hidden in Touch mode.
 * - Attenuates matching bottom corner segment to 25% (0.25f) ghost opacity when the active cursor
 *   overlaps that corner so underlying content stays readable.
 */
@Composable
fun FloatingCornerPromptsOverlay(
    visible: Boolean,
    overlapBottomLeft: Boolean,
    overlapBottomRight: Boolean,
    modifier: Modifier = Modifier,
    buttonLayout: FaceButtonLayout = FaceButtonLayout.NINTENDO,
    extraHints: List<com.example.feature.emulator.DynamicLegendHint> = emptyList(),
    confirmActionLabel: String? = null,
    backActionLabel: String? = null
) {
    val defaultConfirm = stringResource(R.string.legend_confirm)
    val confirmKey = "A"
    val backKey = "B"
    val osAccent = com.example.ui.theme.LocalKoreOsTheme.current.accent

    val leftHints = remember(extraHints, buttonLayout) {
        extraHints
            .filter { it.keyLabel.uppercase(Locale.US) in LeftCornerKeyLabels }
            .map { hint ->
                if (buttonLayout == FaceButtonLayout.XBOX && hint.keyLabel.equals("L2/R2", ignoreCase = true)) {
                    hint.copy(keyLabel = "LT/RT")
                } else {
                    hint
                }
            }
    }
    val rightHints = remember(extraHints, confirmActionLabel, backActionLabel, defaultConfirm, confirmKey, backKey, buttonLayout) {
        buildList {
            add(
                com.example.feature.emulator.DynamicLegendHint(
                    keyLabel = confirmKey,
                    actionLabel = confirmActionLabel ?: defaultConfirm
                )
            )
            if (!backActionLabel.isNullOrBlank()) {
                add(
                    com.example.feature.emulator.DynamicLegendHint(
                        keyLabel = backKey,
                        actionLabel = backActionLabel
                    )
                )
            }
            extraHints
                .filterNot { it.keyLabel.uppercase(Locale.US) in LeftCornerKeyLabels }
                .forEach { hint ->
                    val mappedKey = if (buttonLayout.isNintendoLike) {
                        hint.keyLabel
                    } else {
                        when (hint.keyLabel.uppercase(Locale.US)) {
                            "X" -> "Y"
                            "Y" -> "X"
                            else -> hint.keyLabel
                        }
                    }
                    add(hint.copy(keyLabel = mappedKey))
                }
        }
    }

    val leftTargetAlpha = when {
        !visible || leftHints.isEmpty() -> 0f
        overlapBottomLeft -> 0.25f
        else -> 1f
    }
    val rightTargetAlpha = when {
        !visible || rightHints.isEmpty() -> 0f
        overlapBottomRight -> 0.25f
        else -> 1f
    }

    val barAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "console_prompt_bar_alpha"
    )
    val leftAlpha by animateFloatAsState(
        targetValue = leftTargetAlpha,
        animationSpec = tween(durationMillis = 160),
        label = "corner_prompt_left_alpha"
    )
    val rightAlpha by animateFloatAsState(
        targetValue = rightTargetAlpha,
        animationSpec = tween(durationMillis = 160),
        label = "corner_prompt_right_alpha"
    )

    if (!visible && barAlpha <= 0.01f) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusProperties { canFocus = false }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(28.dp)
                .graphicsLayer { alpha = barAlpha }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0E17).copy(alpha = 0.80f),
                            Color(0xFF070A10).copy(alpha = 0.92f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.04f),
                                osAccent.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.04f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (leftHints.isNotEmpty()) {
                    PromptCluster(
                        hints = leftHints,
                        alpha = leftAlpha,
                        targetAlpha = leftTargetAlpha,
                        accent = osAccent,
                        modifier = Modifier.testTag("corner_prompt_bottom_left")
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (rightHints.isNotEmpty()) {
                    PromptCluster(
                        hints = rightHints,
                        alpha = rightAlpha,
                        targetAlpha = rightTargetAlpha,
                        accent = osAccent,
                        modifier = Modifier.testTag("corner_prompt_bottom_right")
                    )
                }
            }
        }
    }
}

@Composable
private fun PromptCluster(
    hints: List<com.example.feature.emulator.DynamicLegendHint>,
    alpha: Float,
    targetAlpha: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .semantics { this[CornerPromptTargetAlphaKey] = targetAlpha }
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        hints.forEach { hint ->
            PromptPill(keyLabel = hint.keyLabel, actionLabel = hint.actionLabel, accent = accent)
        }
    }
}

@Composable
private fun PromptPill(keyLabel: String, actionLabel: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            color = accent.copy(alpha = 0.14f),
            shape = CircleShape,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = accent
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

