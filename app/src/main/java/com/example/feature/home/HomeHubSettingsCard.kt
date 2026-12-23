package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.feature.settings.LocalSettingsNavigator
import com.example.feature.settings.SettingsRowContainer
import com.example.feature.settings.settingsSubActionHighlight
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

/**
 * Borderless Settings -> General -> Home Hub section matching the rest of Settings,
 * with full controller D-pad row focus and live 2nd-screen guide explanations.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeHubSettingsCard(
    hubState: HomeHubUiState,
    onApplyPreset: (HomeHubPreset) -> Unit,
    onSetTransparentCards: (Boolean) -> Unit,
    onCustomizeHomeNow: () -> Unit,
    onResetHomeToDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navigator = LocalSettingsNavigator.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("settings_home_hub_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DashboardCustomize,
                contentDescription = null,
                tint = KoreCyan,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Home Hub",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = "${hubState.config.widgets.size} active widgets across Main & Companion",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // 1. One-tap Home Layout Presets (D-pad sub-action selectable)
        SettingsRowContainer(rowId = "home_hub_presets") { isFocused, subIdx, _ ->
            val presets = HomeHubPreset.entries
            SideEffect {
                presets.forEachIndexed { idx, preset ->
                    navigator?.registerAction("home_hub_presets", idx) {
                        onApplyPreset(preset)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Home Layout Presets",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "Switch between curated Bento dashboards (changes can be undone on Home).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEachIndexed { idx, preset ->
                        val isSubFocused = isFocused && subIdx == idx
                        Surface(
                            onClick = { onApplyPreset(preset) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSubFocused) KoreCyan.copy(alpha = 0.22f) else ObsidianDeck,
                            border = BorderStroke(
                                width = if (isSubFocused) 2.dp else 1.dp,
                                color = if (isSubFocused) KoreCyan else KoreCyan.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_home_preset_${preset.id}")
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isSubFocused) KoreCyan else Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Transparent Glass Cards Toggle
        SettingsRowContainer(rowId = "home_hub_transparent_cards") { _, _, _ ->
            SideEffect {
                navigator?.registerAction("home_hub_transparent_cards", 0) {
                    onSetTransparentCards(!hubState.config.useTransparentCards)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Transparent Glass Cards",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Applies a translucent finish to Home Bento widgets",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = hubState.config.useTransparentCards,
                    onCheckedChange = onSetTransparentCards,
                    modifier = Modifier.testTag("settings_home_glass_switch")
                )
            }
        }

        // 3. Customize Home Now & Reset Actions
        SettingsRowContainer(rowId = "home_hub_actions") { isFocused, subIdx, _ ->
            SideEffect {
                navigator?.registerAction("home_hub_actions", 0, onCustomizeHomeNow)
                navigator?.registerAction("home_hub_actions", 1, onResetHomeToDefault)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCustomizeHomeNow,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KoreCyan,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 0)
                        .testTag("settings_customize_home_button")
                ) {
                    Icon(Icons.Default.DashboardCustomize, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Customize Home", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onResetHomeToDefault,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 1)
                        .testTag("settings_reset_home_button")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }
        }
    }
}
