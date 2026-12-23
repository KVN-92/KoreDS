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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.settings.SettingsToggleSwitch
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionIconPillButton
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Floating Obsidian Console Glass Tweaks Sheet accessible from the corner Tune button on
 * EVERY Companion page (Home, Speedrun, Trophies, Notes, Quick Apps, Guides, Vitals).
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
    val sheetShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CompanionGlassTokens.DeepScrim.copy(alpha = 0.58f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
            .padding(8.dp)
            .testTag("companion_tweaks_sheet"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        accentColor.copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            ),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CompanionGlassTokens.SheetTop,
                            CompanionGlassTokens.SheetBottom
                        )
                    ),
                    sheetShape
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f)),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "${category.label} Tweaks",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = if (isPerGameOverrideEnabled) {
                                    "Editing custom override for $gameTitle"
                                } else {
                                    "Editing global companion defaults"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = if (isPerGameOverrideEnabled) HardcoreGold else TextSecondary
                            )
                        }
                    }
                    CompanionIconPillButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close tweaks",
                        tint = TextPrimary,
                        size = 32.dp,
                        iconSize = 16.dp,
                        onClick = onDismiss,
                        modifier = Modifier.testTag("companion_tweaks_sheet_close")
                    )
                }

                // Per-Game Override switch
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (isPerGameOverrideEnabled) HardcoreGold.copy(alpha = 0.14f) else CompanionGlassTokens.PanelTop.copy(alpha = 0.80f),
                    border = BorderStroke(
                        1.dp,
                        if (isPerGameOverrideEnabled) HardcoreGold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Override for This Game Only",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isPerGameOverrideEnabled) HardcoreGold else TextPrimary
                            )
                            Text(
                                text = if (isPerGameOverrideEnabled) {
                                    "Changes apply only to $gameTitle"
                                } else {
                                    "Changes apply globally across all games"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                color = TextSecondary
                            )
                        }
                        SettingsToggleSwitch(
                            checked = isPerGameOverrideEnabled,
                            onCheckedChange = onSetPerGameOverride,
                            accentColor = HardcoreGold,
                            modifier = Modifier.testTag("companion_per_game_override_switch")
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Scrollable widget tweaks controls
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
