package com.example.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StayPrimaryPortrait
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.LandscapeTopBarMode
import com.example.data.local.UserSettings
import com.example.system.AppRefreshRate
import com.example.ui.theme.CloudEmerald
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DisplayInputSettingsCard(
    settings: UserSettings,
    isDualScreenModeActive: Boolean,
    supportedRefreshRatesLabel: String,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetSwapPrimaryAndSecondaryScreens: (Boolean) -> Unit,
    onSetAppRefreshRate: (AppRefreshRate) -> Unit,
    onSetGridDensity: (GridDensity) -> Unit,
    onSetLandscapeTopBarMode: (LandscapeTopBarMode) -> Unit,
    onSetHideEmptyConsoles: (Boolean) -> Unit,
    onSetShowHiddenGames: (Boolean) -> Unit,
    onSetCompanionOledDimSeconds: (Int) -> Unit
) {
    SettingsCard(
        title = stringResource(R.string.settings_section_dual_screen),
        icon = {
            Icon(
                Icons.Default.StayPrimaryPortrait,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_display_mode_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.settings_display_mode_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = settings.displayMode == DisplayMode.AUTO,
                onClick = { onSetDisplayMode(DisplayMode.AUTO) },
                label = { Text(stringResource(R.string.settings_display_mode_auto)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("display_mode_auto")
            )
            FilterChip(
                selected = settings.displayMode == DisplayMode.SINGLE_SCREEN,
                onClick = { onSetDisplayMode(DisplayMode.SINGLE_SCREEN) },
                label = { Text(stringResource(R.string.settings_display_mode_single)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("display_mode_single")
            )
            FilterChip(
                selected = settings.displayMode == DisplayMode.DUAL_SCREEN,
                onClick = { onSetDisplayMode(DisplayMode.DUAL_SCREEN) },
                label = { Text(stringResource(R.string.settings_display_mode_dual)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("display_mode_dual")
            )
        }

        AnimatedVisibility(visible = isDualScreenModeActive) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.settings_swap_screens_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.settings_swap_screens_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.swapPrimaryAndSecondaryScreens,
                        onCheckedChange = onSetSwapPrimaryAndSecondaryScreens,
                        modifier = Modifier.testTag("swap_primary_secondary_toggle")
                    )
                }

                // Companion AMOLED Burn-in Protection Auto-Dim Timer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Brightness2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Companion OLED Auto-Dim",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "Fades the secondary AMOLED display to pure black after idle time to prevent burn-in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val dimOptions = listOf(0 to "Off", 30 to "30s", 60 to "1m", 120 to "2m", 300 to "5m")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dimOptions.forEach { (sec, label) ->
                        FilterChip(
                            selected = settings.companionOledDimSeconds == sec,
                            onClick = { onSetCompanionOledDimSeconds(sec) },
                            label = { Text(label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("oled_dim_$sec")
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.settings_refresh_rate_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = settings.appRefreshRate.label,
                style = MaterialTheme.typography.labelMedium,
                color = CloudEmerald
            )
        }
        Text(
            text = stringResource(R.string.settings_refresh_rate_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = settings.appRefreshRate == AppRefreshRate.HZ_30,
                onClick = { onSetAppRefreshRate(AppRefreshRate.HZ_30) },
                label = { Text(stringResource(R.string.settings_refresh_30hz)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("refresh_rate_30")
            )
            FilterChip(
                selected = settings.appRefreshRate == AppRefreshRate.HZ_60,
                onClick = { onSetAppRefreshRate(AppRefreshRate.HZ_60) },
                label = { Text(stringResource(R.string.settings_refresh_60hz)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("refresh_rate_60")
            )
            FilterChip(
                selected = settings.appRefreshRate == AppRefreshRate.HZ_120,
                onClick = { onSetAppRefreshRate(AppRefreshRate.HZ_120) },
                label = { Text(stringResource(R.string.settings_refresh_120hz)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("refresh_rate_120")
            )
        }
        Text(
            text = stringResource(R.string.settings_refresh_supported_prefix, supportedRefreshRatesLabel),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_grid_density_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.settings_grid_density_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = settings.gridDensity == GridDensity.COMPACT,
                onClick = { onSetGridDensity(GridDensity.COMPACT) },
                label = { Text(stringResource(R.string.settings_density_compact)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("density_compact")
            )
            FilterChip(
                selected = settings.gridDensity == GridDensity.COZY,
                onClick = { onSetGridDensity(GridDensity.COZY) },
                label = { Text(stringResource(R.string.settings_density_cozy)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("density_cozy")
            )
            FilterChip(
                selected = settings.gridDensity == GridDensity.SPACIOUS,
                onClick = { onSetGridDensity(GridDensity.SPACIOUS) },
                label = { Text(stringResource(R.string.settings_density_spacious)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("density_spacious")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_landscape_bar_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.settings_landscape_bar_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = settings.landscapeTopBarMode == LandscapeTopBarMode.AUTO,
                onClick = { onSetLandscapeTopBarMode(LandscapeTopBarMode.AUTO) },
                label = { Text(stringResource(R.string.settings_landscape_bar_auto)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("landscape_top_bar_auto")
            )
            FilterChip(
                selected = settings.landscapeTopBarMode == LandscapeTopBarMode.ALWAYS_HOVER,
                onClick = { onSetLandscapeTopBarMode(LandscapeTopBarMode.ALWAYS_HOVER) },
                label = { Text(stringResource(R.string.settings_landscape_bar_hover)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("landscape_top_bar_hover")
            )
            FilterChip(
                selected = settings.landscapeTopBarMode == LandscapeTopBarMode.ALWAYS_AUTO_HIDE,
                onClick = { onSetLandscapeTopBarMode(LandscapeTopBarMode.ALWAYS_AUTO_HIDE) },
                label = { Text(stringResource(R.string.settings_landscape_bar_autohide)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("landscape_top_bar_autohide")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hide Empty Consoles",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Only display consoles with indexed ROMs on Home (can toggle anytime on Library).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = settings.hideEmptyConsoles,
                onCheckedChange = onSetHideEmptyConsoles,
                modifier = Modifier.testTag("settings_hide_empty_switch")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Show Hidden Games",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Reveal games hidden from your library so you can play or unhide them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = settings.showHiddenGames,
                onCheckedChange = onSetShowHiddenGames,
                modifier = Modifier.testTag("settings_show_hidden_switch")
            )
        }
    }
}

/**
 * Dedicated Controller, Haptics & UI Audio Settings card housed in the Controller Settings tab.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ControllerAudioSettingsCard(
    settings: UserSettings,
    onSetButtonLayout: (FaceButtonLayout) -> Unit,
    onSetFocusHaptics: (Boolean) -> Unit,
    onSetUiSoundsEnabled: (Boolean) -> Unit,
    onSetSmoothRepeatScroll: (Boolean) -> Unit,
    onSetAnalogDeadzone: (Float) -> Unit
) {
    SettingsCard(
        title = "Controller, Haptics & Audio",
        icon = {
            Icon(
                Icons.Default.Gamepad,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        Text(
            text = stringResource(R.string.settings_button_layout_title),
            style = MaterialTheme.typography.titleMedium
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = settings.buttonLayout == FaceButtonLayout.NINTENDO,
                onClick = { onSetButtonLayout(FaceButtonLayout.NINTENDO) },
                label = { Text(stringResource(R.string.settings_button_nintendo)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("button_layout_nintendo")
            )
            FilterChip(
                selected = settings.buttonLayout == FaceButtonLayout.XBOX,
                onClick = { onSetButtonLayout(FaceButtonLayout.XBOX) },
                label = { Text(stringResource(R.string.settings_button_xbox)) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("button_layout_xbox")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Analog Stick Deadzone Stepper (0.10 .. 0.45 in 0.05 increments)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Left Stick Deadzone",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Prevents stick drift while navigating consoles and posters (${(settings.analogDeadzone * 100).roundToInt()}%).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        val next = ((settings.analogDeadzone - 0.05f) * 20f).roundToInt() / 20f
                        onSetAnalogDeadzone(next.coerceIn(0.10f, 0.45f))
                    },
                    enabled = settings.analogDeadzone > 0.11f,
                    modifier = Modifier.testTag("deadzone_minus_button")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease deadzone")
                }
                Text(
                    text = String.format(Locale.US, "%.2f", settings.analogDeadzone),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FilledTonalIconButton(
                    onClick = {
                        val next = ((settings.analogDeadzone + 0.05f) * 20f).roundToInt() / 20f
                        onSetAnalogDeadzone(next.coerceIn(0.10f, 0.45f))
                    },
                    enabled = settings.analogDeadzone < 0.44f,
                    modifier = Modifier.testTag("deadzone_plus_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase deadzone")
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "3-Stage Smooth Repeat Scroll",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Hold D-pad or stick to ramp from 220ms hold to medium, then turbo scrolling.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = settings.smoothRepeatScroll,
                onCheckedChange = onSetSmoothRepeatScroll,
                modifier = Modifier.testTag("settings_smooth_repeat_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_haptics_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Rate-limited focus ticks, crisp confirm clicks, favorite pulse, and row-edge boundary thuds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = settings.focusHapticsEnabled,
                onCheckedChange = onSetFocusHaptics,
                modifier = Modifier.testTag("settings_haptics_switch")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "UI Navigation Sound Effects",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Subtle handheld clicks when moving focus, launching games, or hitting grid edges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = settings.uiSoundsEnabled,
                onCheckedChange = onSetUiSoundsEnabled,
                modifier = Modifier.testTag("settings_ui_sounds_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Global Controller Shortcuts",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "• L1 / R1: Switch Main Tabs   • L2 / R2: Settings Tabs / A–Z Letter Jump / Filters\n• X: Quick Game Actions   • Y: Toggle Favorite\n• Select: Search / Voice   • Start: Quick Actions / Surprise Me\n• Right Stick: Scroll Companion / Fast-Page Game Grid",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
