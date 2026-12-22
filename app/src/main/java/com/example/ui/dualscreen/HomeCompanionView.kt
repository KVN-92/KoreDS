package com.example.ui.dualscreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.feature.library.LocalLibraryStats
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper

/**
 * Full-screen Expanded Home Shortcuts & Revamped Controller Reference displayed
 * on the 2nd screen while the user is resting on the Home Hero / welcome state.
 * Stepping down onto a shelf item flips seamlessly to the Game or Android App Inspector.
 */
@Composable
fun HomeCompanionView(
    libraryStats: LocalLibraryStats,
    isScanning: Boolean,
    hapticsEnabled: Boolean,
    onSurpriseMe: () -> Unit,
    onOpenCollections: () -> Unit,
    onScanLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("companion_home_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Spacious Quick Touch Shortcuts Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "HOME SHORTCUTS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = KoreCyan
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpandedHomeShortcutTile(
                    title = "Randomizer",
                    subtitle = "Roll a game",
                    icon = Icons.Default.Casino,
                    accent = KoreCyan,
                    enabled = libraryStats.totalGames > 0,
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onSurpriseMe()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_home_surprise_button")
                )
                ExpandedHomeShortcutTile(
                    title = "Collections",
                    subtitle = "Custom shelves",
                    icon = Icons.Default.CollectionsBookmark,
                    accent = HardcoreGold,
                    enabled = true,
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onOpenCollections()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_home_collections_button")
                )
                ExpandedHomeShortcutTile(
                    title = if (isScanning) "Scanning…" else "Scan ROMs",
                    subtitle = "Refresh folders",
                    icon = Icons.Default.Refresh,
                    accent = CloudEmerald,
                    enabled = !isScanning,
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onScanLibrary()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_home_scan_button")
                )
            }
        }

        // Expanded Revamped Controller Reference Guide
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_home_controls_guide")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = KoreCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "CONTROLLER SHORTCUTS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                ShortcutReferenceRow("Tap Y", "Search across library & apps", KoreCyan)
                ShortcutReferenceRow("Hold Y", "Favorite game / Pin Android app", HardcoreGold)
                ShortcutReferenceRow("Tap X", "Context action (Collections, Sort, Sync)", LuminousIndigo)
                ShortcutReferenceRow("Hold X", "Swap top & bottom displays", ScrapeLavender)
                ShortcutReferenceRow("Tap START", "Open Quick Settings Blade", SoftcoreSky)
                ShortcutReferenceRow("Hold START", "Game Quick Actions / Page tools", AndroidGreen)
                ShortcutReferenceRow("SELECT", "Game Randomizer (Surprise Me)", CloudEmerald)
                ShortcutReferenceRow("L2 / R2", "A–Z jump, App pages, Emu filter", MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun ExpandedHomeShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (enabled) 0.14f else 0.05f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.5f else 0.2f)),
        modifier = modifier
            .heightIn(min = 78.dp)
            .focusProperties { canFocus = false }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ShortcutReferenceRow(
    keyBadge: String,
    action: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = keyBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1
                )
            }
        }
        Text(
            text = action,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
