package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * In-Companion slide-up Tweaks Sheet accessible from the subtle corner gear button on
 * EVERY Companion page (Home, Speedrun, Trophies, Notes, Quick Apps, Guides, Vitals).
 * Includes the optional "Override for This Game Only" toggle so users can tweak globally
 * by default or isolate custom settings for a specific game.
 */
@Composable
fun CompanionTweaksSheet(
    category: CompanionSettingsCategory,
    gameTitle: String,
    isPerGameOverrideEnabled: Boolean,
    tweaks: CompanionTweaksConfig,
    accentColor: Color,
    onSetPerGameOverride: (Boolean) -> Unit,
    onUpdateTweaks: ((CompanionTweaksConfig) -> CompanionTweaksConfig) -> Unit,
    onResetCategory: (CompanionSettingsCategory) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
            .padding(10.dp)
            .testTag("companion_tweaks_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianDeck,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "${category.label} Tweaks",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = if (isPerGameOverrideEnabled) {
                                    "Editing custom override for $gameTitle"
                                } else {
                                    "Editing global companion defaults"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPerGameOverrideEnabled) HardcoreGold else TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("companion_tweaks_sheet_close")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close tweaks", tint = TextPrimary)
                    }
                }

                // Per-Game Override switch
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isPerGameOverrideEnabled) HardcoreGold.copy(alpha = 0.14f) else SlateElevated,
                    border = BorderStroke(1.dp, if (isPerGameOverrideEnabled) HardcoreGold else HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Override for This Game Only",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isPerGameOverrideEnabled) HardcoreGold else TextPrimary
                            )
                            Text(
                                text = if (isPerGameOverrideEnabled) {
                                    "Changes apply only to $gameTitle"
                                } else {
                                    "Changes apply globally across all games"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = isPerGameOverrideEnabled,
                            onCheckedChange = onSetPerGameOverride,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianDeck,
                                checkedTrackColor = HardcoreGold
                            ),
                            modifier = Modifier.testTag("companion_per_game_override_switch")
                        )
                    }
                }

                // Scrollable widget tweaks controls
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompanionWidgetTweaksPanel(
                        category = category,
                        tweaks = tweaks,
                        accentColor = accentColor,
                        onUpdateTweaks = onUpdateTweaks,
                        onResetCategory = onResetCategory
                    )
                }
            }
        }
    }
}
