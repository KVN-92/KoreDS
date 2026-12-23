package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StayPrimaryPortrait
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.util.KoreFormatters
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.feature.library.ConsoleFolderItem
import com.example.model.ConsoleSystem
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KoreHardwareShapes
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.SpaceGroteskDisplayFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val osTheme = LocalKoreOsTheme.current
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = isFocused || isHighlighted
    val cardShape = KoreHardwareShapes.ConsolePlate
    val accent = consoleAccentColor(item.system.accentColorHex)
    val floatOffsetDp: State<Float>? = if (active && !osTheme.reduceMotion) {
        val transition = rememberInfiniteTransition(label = "console_diorama_float_${item.system.slug}")
        transition.animateFloat(
            initialValue = -2.2f,
            targetValue = 2.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "console_diorama_y_${item.system.slug}"
        )
    } else {
        null
    }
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
                accentColor = accent,
                focusedScale = 1.028f,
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
            containerColor = KoreConsoleTokens.GlassTop.copy(alpha = 0.90f)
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
                                listOf(AmoledBlack.copy(alpha = 0.20f), AmoledBlack.copy(alpha = 0.88f))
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
                                    accent.copy(alpha = if (active) 0.30f else 0.20f),
                                    KoreConsoleTokens.GlassTop,
                                    KoreConsoleTokens.GlassBottom
                                )
                            )
                        )
                )
                // Diagonal brushed metallic catch sheen
                val sheenPath = remember { androidx.compose.ui.graphics.Path() }
                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                    sheenPath.reset()
                    sheenPath.moveTo(size.width * 0.26f, 0f)
                    sheenPath.lineTo(size.width * 0.62f, 0f)
                    sheenPath.lineTo(size.width * 0.16f, size.height)
                    sheenPath.lineTo(0f, size.height)
                    sheenPath.close()
                    drawPath(
                        path = sheenPath,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.06f), Color.Transparent)
                        )
                    )
                }
                // Studio-lit vector console hardware art with 3DS-inspired gentle hover float diorama
                ConsoleHardwareSilhouetteArt(
                    slug = item.system.slug,
                    accentColor = accent,
                    alpha = if (active) 1.0f else 0.86f,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp, top = 6.dp, bottom = 6.dp)
                        .size(if (cardHeight < 118.dp) 80.dp else 102.dp)
                        .graphicsLayer {
                            translationY = (floatOffsetDp?.value ?: 0f).dp.toPx()
                        }
                )
            }

            // Razor 2dp top hardware accent bar
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = if (active) 0.95f else 0.55f), accent.copy(alpha = 0.18f), Color.Transparent)
                        )
                    )
            )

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
                        color = accent.copy(alpha = 0.20f),
                        shape = KoreHardwareShapes.Tag,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = iconForConsole(item.system.slug),
                                contentDescription = item.system.shortBadge,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = item.system.shortBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = TextPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Bare etched monospace title count (zero floating bubble pills)
                    Text(
                        text = if (item.gameCount < 100) {
                            String.format(Locale.US, "%02d", item.gameCount)
                        } else {
                            item.gameCount.toString()
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            letterSpacing = 0.6.sp
                        ),
                        color = if (item.gameCount > 0) accent else TextMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Column {
                    val subtitleLabel = when {
                        item.system.isDualScreenNative -> "2X SCREEN • ${item.system.manufacturer.uppercase(Locale.US)}"
                        item.system.isVirtualAndroid -> "ANDROID APPS"
                        else -> item.system.manufacturer.uppercase(Locale.US)
                    }
                    Text(
                        text = subtitleLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.7.sp
                        ),
                        color = if (item.system.isDualScreenNative) accent else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.system.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGroteskDisplayFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextPrimary,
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
    val cardShape = KoreHardwareShapes.Poster
    val accent = consoleAccentColor(consoleSystem?.accentColorHex ?: 0xFF00E5FF)
    val coverModel = game.boxartUrl ?: game.titleScreenUrl
    val posterRequest = remember(coverModel) {
        coverModel?.takeIf { it.isNotBlank() }?.let { uri ->
            ImageRequest.Builder(context)
                .data(uri)
                .size(480, 640)
                .crossfade(120)
                .build()
        }
    }
    val compactCover = cardHeight != null && cardHeight < 145.dp

    Card(
        modifier = modifier
            .then(if (cardHeight != null) Modifier.fillMaxWidth().height(cardHeight) else Modifier)
            .graphicsLayer {
                val pressedScale = if (isPressed) 0.965f else 1f
                scaleX = pressedScale
                scaleY = pressedScale
            }
            .koreConsoleFocusHalo(
                focused = active,
                shape = cardShape,
                accentColor = accent,
                focusedScale = 1.028f,
                restingBorderColor = Color.White.copy(alpha = 0.14f)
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
        colors = CardDefaults.cardColors(containerColor = KoreConsoleTokens.GlassBottom),
        border = null
    ) {
        // Full-stage edge-to-edge box art container (zero clunky bottom footer bar)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (cardHeight != null) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.aspectRatio((consoleSystem?.posterAspectRatio ?: 0.78f).coerceIn(0.68f, 1.08f))
                    }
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
                BespokeConsoleCoverPlaceholder(
                    title = game.displayTitle,
                    consoleSlug = game.consoleSlug,
                    shortBadge = consoleSystem?.shortBadge ?: game.consoleSlug.uppercase(Locale.US),
                    accentColor = accent,
                    compact = compactCover
                )
            }

            // Subtle top-left diagonal metallic gloss reflection
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.015f),
                            Color.Transparent
                        ),
                        start = androidx.compose.ui.geometry.Offset.Zero,
                        end = androidx.compose.ui.geometry.Offset(size.width * 0.65f, size.height * 0.55f)
                    )
                )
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
                            icon = KoreOsIcons.Star,
                            contentDescription = "Favorite",
                            tint = HardcoreGold
                        )
                    }
                    if (game.hasManualEmulatorOverride) {
                        CornerBadgePill(
                            icon = KoreOsIcons.Tune,
                            contentDescription = "Custom Emulator Override",
                            tint = accent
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

            // RetroAchievements Mini Badge (compact chamfered top-right tag)
            if (!pureArtMode && game.raTotalAchievements > 0) {
                Surface(
                    color = KoreConsoleTokens.DeepScrim.copy(alpha = 0.86f),
                    shape = KoreHardwareShapes.Tag,
                    border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = KoreOsIcons.Trophies,
                            contentDescription = "Achievements",
                            tint = if (game.raUnlockedHardcore > 0) HardcoreGold else SoftcoreSky,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${maxOf(game.raUnlockedHardcore, game.raUnlockedSoftcore)}/${game.raTotalAchievements}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextPrimary
                        )
                    }
                }
            }

            // Pure Art Wall + Focused Title Overlay (Single-Screen only; Dual-Screen shows metadata on Screen 2)
            androidx.compose.animation.AnimatedVisibility(
                visible = active && !pureArtMode,
                enter = androidx.compose.animation.fadeIn(tween(150)),
                exit = androidx.compose.animation.fadeOut(tween(110)),
                modifier = Modifier.align(Alignment.BottomStart)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF050608).copy(alpha = 0.80f),
                                    Color(0xFF050608).copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                        .testTag("game_card_focus_title_overlay")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = game.displayTitle,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = SpaceGroteskDisplayFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val playTimeLabel = com.example.system.PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs)
                        val subtitleStat = when {
                            playTimeLabel.isNotBlank() && game.launchCount > 0 -> "$playTimeLabel • ${game.launchCount}x"
                            playTimeLabel.isNotBlank() -> playTimeLabel
                            game.launchCount > 0 -> "${game.launchCount}x played"
                            else -> formatBytes(game.fileSizeBytes)
                        }
                        Text(
                            text = "${consoleSystem?.shortBadge ?: game.consoleSlug.uppercase(Locale.US)} • $subtitleStat",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (game.launchCount > 0 || playTimeLabel.isNotBlank()) CloudEmerald else accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
    tint: Color
) {
    Surface(
        color = KoreConsoleTokens.DeepScrim.copy(alpha = 0.86f),
        shape = KoreHardwareShapes.Tag,
        border = BorderStroke(0.9.dp, tint.copy(alpha = 0.65f))
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .padding(3.5.dp)
                .size(11.dp)
        )
    }
}

val CornerPromptTargetAlphaKey = SemanticsPropertyKey<Float>("CornerPromptTargetAlpha")

private val LeftCornerKeyLabels = setOf("L2/R2", "LT/RT", "SELECT", "START", "L1/R1", "LB/RB")

/**
 * Slim (32.dp) translucent Matte Carbon bottom console prompt bar with chamfered hardware keycaps.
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
    val osTheme = LocalKoreOsTheme.current
    val osAccent = osTheme.accent
    val reduceMotion = osTheme.reduceMotion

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

    val fadeInMs = if (reduceMotion) 0 else 700
    val fadeOutMs = if (reduceMotion) 0 else 120
    val barAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (visible) fadeInMs else fadeOutMs,
            easing = FastOutSlowInEasing
        ),
        label = "console_prompt_bar_alpha"
    )
    val leftAlpha by animateFloatAsState(
        targetValue = leftTargetAlpha,
        animationSpec = tween(
            durationMillis = if (visible) fadeInMs else fadeOutMs,
            easing = FastOutSlowInEasing
        ),
        label = "corner_prompt_left_alpha"
    )
    val rightAlpha by animateFloatAsState(
        targetValue = rightTargetAlpha,
        animationSpec = tween(
            durationMillis = if (visible) fadeInMs else fadeOutMs,
            easing = FastOutSlowInEasing
        ),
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
                .height(32.dp)
                .graphicsLayer { alpha = barAlpha }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF050608).copy(alpha = 0.88f)
                        )
                    )
                )
        ) {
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
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            color = KoreConsoleTokens.GlassTop.copy(alpha = 0.90f),
            shape = KoreHardwareShapes.Keycap,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.48f))
        ) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = accent
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
            )
        }
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = SpaceGroteskDisplayFamily,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

