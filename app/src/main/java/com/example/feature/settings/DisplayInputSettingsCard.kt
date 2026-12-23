package com.example.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StayPrimaryPortrait
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.UserSettings
import com.example.system.AppRefreshRate
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DisplayInputSettingsCard(
    settings: UserSettings,
    isDualScreenModeActive: Boolean,
    supportedRefreshRatesLabel: String,
    onSetImmersiveMode: (Boolean) -> Unit,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetSwapPrimaryAndSecondaryScreens: (Boolean) -> Unit,
    onSetAppRefreshRate: (AppRefreshRate) -> Unit,
    onSetGridDensity: (GridDensity) -> Unit,
    onSetShowHiddenGames: (Boolean) -> Unit,
    onSetShowAppsPage: (Boolean) -> Unit = {},
    onSetShowCloudPage: (Boolean) -> Unit,
    onSetShowTrophiesPage: (Boolean) -> Unit,
    onSetShowDownloadsPage: (Boolean) -> Unit = {},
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
        // 1. Immersion Mode (True Full Screen - Default ON)
        SettingsRowContainer(rowId = "immersive_mode") { _, _, _ ->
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
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.settings_immersive_mode_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.settings_immersive_mode_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.immersiveMode,
                    onCheckedChange = onSetImmersiveMode,
                    modifier = Modifier.testTag("settings_immersive_mode_switch")
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // 2. Display Mode
        SettingsRowContainer(rowId = "display_mode") { _, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        }

        AnimatedVisibility(visible = isDualScreenModeActive) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                SettingsRowContainer(rowId = "swap_screens") { _, _, _ ->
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
                }

                // Companion AMOLED Burn-in Protection Auto-Dim Timer
                SettingsRowContainer(rowId = "companion_oled_dim") { _, _, _ ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // 3. Refresh Rate
        SettingsRowContainer(rowId = "refresh_rate") { _, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // 4. Grid Density
        SettingsRowContainer(rowId = "grid_density") { _, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // 5. Show Hidden Games
        SettingsRowContainer(rowId = "show_hidden_games") { _, _, _ ->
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

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // 6. Optional Top-Bar Page Visibility Toggles (Apps, Cloud, Trophies, Downloads)
        SettingsRowContainer(rowId = "show_apps_page") { _, _, _ ->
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
                        imageVector = Icons.Default.Android,
                        contentDescription = null,
                        tint = com.example.ui.theme.AndroidGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Show Android Apps Page",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Show the dedicated Apps tab in the top bar (hide if you prefer Home's Favorite Apps widget)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = settings.showAppsPage,
                    onCheckedChange = onSetShowAppsPage,
                    modifier = Modifier.testTag("settings_show_apps_switch")
                )
            }
        }

        SettingsRowContainer(rowId = "show_cloud_page") { _, _, _ ->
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
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = CloudEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.settings_show_cloud_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.settings_show_cloud_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = settings.showCloudPage,
                    onCheckedChange = onSetShowCloudPage,
                    modifier = Modifier.testTag("settings_show_cloud_switch")
                )
            }
        }

        SettingsRowContainer(rowId = "show_trophies_page") { _, _, _ ->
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
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = HardcoreGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.settings_show_trophies_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.settings_show_trophies_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = settings.showTrophiesPage,
                    onCheckedChange = onSetShowTrophiesPage,
                    modifier = Modifier.testTag("settings_show_trophies_switch")
                )
            }
        }

        SettingsRowContainer(rowId = "show_downloads_page") { _, _, _ ->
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
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Show Downloads Page",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Show the Downloads manager tab in the top bar (hide if you don't queue Cloud ROM downloads)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = settings.showDownloadsPage,
                    onCheckedChange = onSetShowDownloadsPage,
                    modifier = Modifier.testTag("settings_show_downloads_switch")
                )
            }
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
    isControllerTestCapturing: Boolean = false,
    onToggleControllerTestCapturing: (Boolean) -> Unit = {},
    onSetButtonLayout: (FaceButtonLayout) -> Unit,
    onSetSwapPhysicalAbSignals: (Boolean) -> Unit,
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
        SettingsRowContainer(rowId = "button_layout") { _, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        }

        SettingsRowContainer(rowId = "swap_ab_signals") { _, _, _ ->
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
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.settings_swap_ab_signals_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.settings_swap_ab_signals_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = settings.swapPhysicalAbSignals,
                    onCheckedChange = onSetSwapPhysicalAbSignals,
                    modifier = Modifier.testTag("settings_swap_ab_signals_switch")
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Analog Stick Deadzone Stepper (0.10 .. 0.45 in 0.05 increments)
        SettingsRowContainer(rowId = "analog_deadzone") { _, _, _ ->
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
        }

        SettingsRowContainer(rowId = "smooth_repeat") { _, _, _ ->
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
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        SettingsRowContainer(rowId = "focus_haptics") { _, _, _ ->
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
        }

        SettingsRowContainer(rowId = "ui_sounds") { _, _, _ ->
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
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        // Opt-in Controller Input Tester (activates live gamepad diagram on Companion Deck)
        val navigator = LocalSettingsNavigator.current
        SideEffect {
            navigator?.registerAction("controller_tester", 0) {
                onToggleControllerTestCapturing(!isControllerTestCapturing)
            }
        }
        SettingsRowContainer(rowId = "controller_tester") { _, _, _ ->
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
                        imageVector = Icons.Default.Gamepad,
                        contentDescription = null,
                        tint = if (isControllerTestCapturing) CloudEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Controller Input Tester",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isControllerTestCapturing) {
                                "Capturing gamepad inputs live on the 2nd screen."
                            } else {
                                "Open the live button and analog stick diagnostic view on the companion screen."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                if (isControllerTestCapturing) {
                    Button(
                        onClick = { onToggleControllerTestCapturing(false) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_controller_tester_button")
                    ) {
                        Text("Stop Test")
                    }
                } else {
                    FilledTonalButton(
                        onClick = { onToggleControllerTestCapturing(true) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_controller_tester_button")
                    ) {
                        Text("Start Test")
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Revamped Controller Shortcuts",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "• LB / RB: Switch Pages   • L2 / R2: A–Z Jump / Android Page / Emulator Filter\n• Tap Y: Search   • Hold Y (400ms): Favorite Game / Pin App\n• Tap X: Context Action (Collections / Scan / Sort / Hide / Sync / Clear / Reset)   • Hold X: Swap Screens\n• Tap START: Quick Settings Blade   • Hold START: Game Quick Actions / Page Tools   • SELECT: Randomizer",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
