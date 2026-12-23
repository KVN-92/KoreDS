package com.example.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.feature.settings.LocalSettingsNavigator
import com.example.feature.settings.SettingsAccent
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.settings.SettingsCard
import com.example.feature.settings.SettingsDivider
import com.example.feature.settings.SettingsFlatSwitchRow
import com.example.feature.settings.SettingsOptionPill
import com.example.feature.settings.SettingsRowContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Borderless Settings -> General -> Home Hub section matching the rest of Settings,
 * with full controller D-pad row focus (including Left/Right toggle on Glass Cards)
 * and live 2nd-screen guide explanations.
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

    SettingsCard(
        title = "Home Hub",
        subtitle = "${hubState.config.widgets.size} active widgets across Main & Companion",
        icon = {
            Icon(
                imageVector = Icons.Default.DashboardCustomize,
                contentDescription = null,
                tint = SettingsAccent
            )
        },
        modifier = modifier.testTag("settings_home_hub_card")
    ) {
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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Home Layout Presets",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                    Text(
                        text = "Switch between curated Bento dashboards (changes can be undone on Home).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presets.forEachIndexed { idx, preset ->
                        SettingsOptionPill(
                            label = preset.label,
                            selected = false,
                            isSubFocused = isFocused && subIdx == idx,
                            onClick = {
                                navigator?.focusRowById("home_hub_presets")
                                onApplyPreset(preset)
                            },
                            modifier = Modifier.testTag("settings_home_preset_${preset.id}")
                        )
                    }
                }
            }
        }

        SettingsDivider()

        // 2. Transparent Glass Cards Toggle (supports Left=Off, Right=On, Confirm=Flip via RegisteredToggle)
        SideEffect {
            navigator?.registerToggle(
                rowId = "home_hub_transparent_cards",
                currentValue = { hubState.config.useTransparentCards },
                onSetValue = onSetTransparentCards
            )
        }
        SettingsFlatSwitchRow(
            rowId = "home_hub_transparent_cards",
            title = "Transparent Glass Cards",
            subtitle = "Applies a translucent finish to Home Bento widgets",
            checked = hubState.config.useTransparentCards,
            onCheckedChange = onSetTransparentCards,
            switchTestTag = "settings_home_glass_switch"
        )

        SettingsDivider()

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
                SettingsActionButton(
                    label = "Customize Home",
                    icon = Icons.Default.DashboardCustomize,
                    style = SettingsActionButtonStyle.PRIMARY,
                    isSubFocused = isFocused && subIdx == 0,
                    onClick = {
                        navigator?.focusRowById("home_hub_actions")
                        onCustomizeHomeNow()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_customize_home_button")
                )
                SettingsActionButton(
                    label = "Reset",
                    icon = Icons.Default.RestartAlt,
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused && subIdx == 1,
                    onClick = {
                        navigator?.focusRowById("home_hub_actions")
                        onResetHomeToDefault()
                    },
                    modifier = Modifier.testTag("settings_reset_home_button")
                )
            }
        }
    }
}
