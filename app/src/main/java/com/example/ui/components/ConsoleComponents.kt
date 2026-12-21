package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StayPrimaryPortrait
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.model.ConsoleSystem
import com.example.ui.ConsoleFolderItem
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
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

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "—"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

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
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || isHighlighted
    val scale by animateFloatAsState(
        targetValue = if (active) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "console_card_scale"
    )
    val accent = consoleAccentColor(item.system.accentColorHex)

    Card(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("console_card_${item.system.slug}")
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onFocused()
                }
            }
            .focusable()
            .clickable {
                onFocused()
                onClick()
            },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(
            width = if (active) 2.5.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
        ) {
            if (!item.customCoverUri.isNullOrBlank()) {
                AsyncImage(
                    model = item.customCoverUri,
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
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
                                color = MaterialTheme.colorScheme.onBackground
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
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                Column {
                    if (item.system.isDualScreenNative) {
                        Text(
                            text = "2X SCREEN NATIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Text(
                            text = item.system.manufacturer.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.system.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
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
    onFocused: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || isHighlighted
    val scale by animateFloatAsState(
        targetValue = if (active) 1.035f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "game_poster_scale"
    )
    val accent = consoleAccentColor(consoleSystem?.accentColorHex ?: 0xFF00E5FF)
    val coverModel = game.boxartUrl ?: game.titleScreenUrl

    Card(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("game_card_${game.id.hashCode()}")
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onFocused()
                }
            }
            .focusable()
            .clickable {
                onFocused()
                onClick()
            },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            width = if (active) 2.5.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio((consoleSystem?.posterAspectRatio ?: 1f).coerceIn(0.68f, 1.15f))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.22f), ObsidianDeck)
                        )
                    )
            ) {
                if (!coverModel.isNullOrBlank()) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = game.title,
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
                            text = game.consoleSlug.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }

                // RetroAchievements Mini Badge if matched
                if (game.raTotalAchievements > 0) {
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (game.launchCount > 0) "${game.launchCount}x played" else formatBytes(game.fileSizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (game.launchCount > 0) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = game.consoleSlug.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
fun ControllerPromptBar(
    buttonLayout: FaceButtonLayout,
    modifier: Modifier = Modifier
) {
    val confirmGlyph = if (buttonLayout == FaceButtonLayout.NINTENDO) "A (East)" else "A (South)"
    val backGlyph = if (buttonLayout == FaceButtonLayout.NINTENDO) "B (South)" else "B (East)"

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PromptPill(keyLabel = "L1 / R1", actionLabel = stringResource(R.string.legend_tabs))
                PromptPill(keyLabel = confirmGlyph, actionLabel = stringResource(R.string.legend_confirm))
                PromptPill(keyLabel = backGlyph, actionLabel = stringResource(R.string.legend_back))
            }
            Text(
                text = if (buttonLayout == FaceButtonLayout.NINTENDO) "NINTENDO ABXY" else "XBOX ABXY",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PromptPill(keyLabel: String, actionLabel: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = keyLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
