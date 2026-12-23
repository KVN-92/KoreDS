package com.example.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brightness2
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StayPrimaryPortrait
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConsoleBackdropStyle
import com.example.data.local.ConsoleSoundPack
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.OsThemeAccent
import com.example.data.local.UserSettings
import com.example.system.AppRefreshRate
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DisplaySettingsCard(
    settings: UserSettings,
    isDualScreenModeActive: Boolean,
    supportedRefreshRatesLabel: String,
    onSetImmersiveMode: (Boolean) -> Unit,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetSwapPrimaryAndSecondaryScreens: (Boolean) -> Unit,
    onSetAppRefreshRate: (AppRefreshRate) -> Unit,
    onSetCompanionOledDimSeconds: (Int) -> Unit
) {
    val navigator = LocalSettingsNavigator.current

    SettingsCard(
        title = stringResource(R.string.settings_section_dual_screen),
        icon = {
            Icon(
                Icons.Default.StayPrimaryPortrait,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        // 1. Immersion Mode (True Full Screen - Default ON)
        SettingsFlatSwitchRow(
            rowId = "immersive_mode",
            title = stringResource(R.string.settings_immersive_mode_title),
            subtitle = stringResource(R.string.settings_immersive_mode_desc),
            checked = settings.immersiveMode,
            onCheckedChange = onSetImmersiveMode,
            switchTestTag = "settings_immersive_mode_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )

        SettingsDivider()

        // 2. Display Mode
        SettingsRowContainer(rowId = "display_mode") { isFocused, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_display_mode_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_display_mode_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_display_mode_auto),
                        selected = settings.displayMode == DisplayMode.AUTO,
                        isSubFocused = isFocused && settings.displayMode == DisplayMode.AUTO,
                        onClick = {
                            navigator?.focusRowById("display_mode")
                            onSetDisplayMode(DisplayMode.AUTO)
                        },
                        modifier = Modifier.testTag("display_mode_auto")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_display_mode_single),
                        selected = settings.displayMode == DisplayMode.SINGLE_SCREEN,
                        isSubFocused = isFocused && settings.displayMode == DisplayMode.SINGLE_SCREEN,
                        onClick = {
                            navigator?.focusRowById("display_mode")
                            onSetDisplayMode(DisplayMode.SINGLE_SCREEN)
                        },
                        modifier = Modifier.testTag("display_mode_single")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_display_mode_dual),
                        selected = settings.displayMode == DisplayMode.DUAL_SCREEN,
                        isSubFocused = isFocused && settings.displayMode == DisplayMode.DUAL_SCREEN,
                        onClick = {
                            navigator?.focusRowById("display_mode")
                            onSetDisplayMode(DisplayMode.DUAL_SCREEN)
                        },
                        modifier = Modifier.testTag("display_mode_dual")
                    )
                }
            }
        }

        AnimatedVisibility(visible = isDualScreenModeActive) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsDivider()

                SettingsFlatSwitchRow(
                    rowId = "swap_screens",
                    title = stringResource(R.string.settings_swap_screens_title),
                    subtitle = stringResource(R.string.settings_swap_screens_desc),
                    checked = settings.swapPrimaryAndSecondaryScreens,
                    onCheckedChange = onSetSwapPrimaryAndSecondaryScreens,
                    switchTestTag = "swap_primary_secondary_toggle",
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = null,
                            tint = SettingsAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                )

                // Companion AMOLED Burn-in Protection Auto-Dim Timer
                SettingsRowContainer(rowId = "companion_oled_dim") { isFocused, _, _ ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Brightness2,
                                contentDescription = null,
                                tint = SettingsAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Companion OLED Auto-Dim",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Fades the secondary AMOLED display to pure black after idle time to prevent burn-in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        val dimOptions = listOf(0 to "Off", 30 to "30s", 60 to "1m", 120 to "2m", 300 to "5m")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            dimOptions.forEach { (sec, label) ->
                                val isSel = settings.companionOledDimSeconds == sec
                                SettingsOptionPill(
                                    label = label,
                                    selected = isSel,
                                    isSubFocused = isFocused && isSel,
                                    onClick = {
                                        navigator?.focusRowById("companion_oled_dim")
                                        onSetCompanionOledDimSeconds(sec)
                                    },
                                    modifier = Modifier.testTag("oled_dim_$sec")
                                )
                            }
                        }
                    }
                }
            }
        }

        SettingsDivider()

        // 3. Refresh Rate
        SettingsRowContainer(rowId = "refresh_rate") { isFocused, _, _ ->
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
                            tint = SettingsAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_refresh_rate_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    }
                    SettingsStatusBadge(
                        text = settings.appRefreshRate.label,
                        accent = CloudEmerald
                    )
                }
                Text(
                    text = stringResource(R.string.settings_refresh_rate_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_refresh_30hz),
                        selected = settings.appRefreshRate == AppRefreshRate.HZ_30,
                        isSubFocused = isFocused && settings.appRefreshRate == AppRefreshRate.HZ_30,
                        onClick = {
                            navigator?.focusRowById("refresh_rate")
                            onSetAppRefreshRate(AppRefreshRate.HZ_30)
                        },
                        modifier = Modifier.testTag("refresh_rate_30")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_refresh_60hz),
                        selected = settings.appRefreshRate == AppRefreshRate.HZ_60,
                        isSubFocused = isFocused && settings.appRefreshRate == AppRefreshRate.HZ_60,
                        onClick = {
                            navigator?.focusRowById("refresh_rate")
                            onSetAppRefreshRate(AppRefreshRate.HZ_60)
                        },
                        modifier = Modifier.testTag("refresh_rate_60")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_refresh_120hz),
                        selected = settings.appRefreshRate == AppRefreshRate.HZ_120,
                        isSubFocused = isFocused && settings.appRefreshRate == AppRefreshRate.HZ_120,
                        onClick = {
                            navigator?.focusRowById("refresh_rate")
                            onSetAppRefreshRate(AppRefreshRate.HZ_120)
                        },
                        modifier = Modifier.testTag("refresh_rate_120")
                    )
                }
                Text(
                    text = stringResource(R.string.settings_refresh_supported_prefix, supportedRefreshRatesLabel),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSettingsCard(
    settings: UserSettings,
    onSetPerPageThemesEnabled: (Boolean) -> Unit = {},
    onSetOsThemeAccent: (OsThemeAccent) -> Unit = {},
    onSetAtmosphericBackdropEnabled: (Boolean) -> Unit = {},
    onSetConsoleBackdropStyle: (ConsoleBackdropStyle) -> Unit = {},
    onSetReduceMotion: (Boolean) -> Unit = {},
    onSetGridDensity: (GridDensity) -> Unit
) {
    val navigator = LocalSettingsNavigator.current

    SettingsCard(
        title = "Appearance & Motion",
        icon = {
            Icon(
                Icons.Default.Palette,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        SettingsFlatSwitchRow(
            rowId = "per_page_themes",
            title = "Per-Page Colored Themes",
            subtitle = "Gives each page its own unique colored accent across both primary and companion screens.",
            checked = settings.perPageThemesEnabled,
            onCheckedChange = onSetPerPageThemesEnabled,
            switchTestTag = "settings_per_page_themes_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )

        SettingsRowContainer(rowId = "os_theme_accent") { isFocused, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = SettingsAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "OS Theme Accent",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Global accent color used when Per-Page Colored Themes is turned off.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OsThemeAccent.entries.forEach { entry ->
                        val isSel = settings.osThemeAccent == entry
                        val swatchColor = Color(entry.colorHex)
                        SettingsOptionPill(
                            label = entry.label,
                            selected = isSel,
                            isSubFocused = isFocused && isSel,
                            accentColor = swatchColor,
                            onClick = {
                                navigator?.focusRowById("os_theme_accent")
                                onSetOsThemeAccent(entry)
                            },
                            modifier = Modifier.testTag("os_accent_${entry.id}")
                        )
                    }
                }
            }
        }

        SettingsFlatSwitchRow(
            rowId = "atmospheric_backdrop",
            title = "Live Atmospheric Backdrop",
            subtitle = "Softly blurs focused game artwork behind translucent Obsidian glass surfaces.",
            checked = settings.atmosphericBackdropEnabled,
            onCheckedChange = onSetAtmosphericBackdropEnabled,
            switchTestTag = "settings_atmospheric_backdrop_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.BlurOn,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )

        SettingsRowContainer(rowId = "console_backdrop_style") { isFocused, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BlurOn,
                        contentDescription = null,
                        tint = SettingsAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Backdrop Canvas Style",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Text(
                            text = settings.consoleBackdropStyle.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConsoleBackdropStyle.entries.forEach { style ->
                        val isSel = settings.consoleBackdropStyle == style
                        SettingsOptionPill(
                            label = style.label,
                            selected = isSel,
                            isSubFocused = isFocused && isSel,
                            onClick = {
                                navigator?.focusRowById("console_backdrop_style")
                                onSetConsoleBackdropStyle(style)
                            },
                            modifier = Modifier.testTag("backdrop_style_${style.id}")
                        )
                    }
                }
            }
        }

        SettingsFlatSwitchRow(
            rowId = "reduce_motion",
            title = "Reduce Motion (Static Focus)",
            subtitle = "Disables focus scale lift, shimmer sweep, breathing glow, and boot intro animations.",
            checked = settings.reduceMotion,
            onCheckedChange = onSetReduceMotion,
            switchTestTag = "settings_reduce_motion_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Animation,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )

        SettingsDivider()

        // Grid Density
        SettingsRowContainer(rowId = "grid_density") { isFocused, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_grid_density_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_grid_density_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_density_compact),
                        selected = settings.gridDensity == GridDensity.COMPACT,
                        isSubFocused = isFocused && settings.gridDensity == GridDensity.COMPACT,
                        onClick = {
                            navigator?.focusRowById("grid_density")
                            onSetGridDensity(GridDensity.COMPACT)
                        },
                        modifier = Modifier.testTag("density_compact")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_density_cozy),
                        selected = settings.gridDensity == GridDensity.COZY,
                        isSubFocused = isFocused && settings.gridDensity == GridDensity.COZY,
                        onClick = {
                            navigator?.focusRowById("grid_density")
                            onSetGridDensity(GridDensity.COZY)
                        },
                        modifier = Modifier.testTag("density_cozy")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_density_spacious),
                        selected = settings.gridDensity == GridDensity.SPACIOUS,
                        isSubFocused = isFocused && settings.gridDensity == GridDensity.SPACIOUS,
                        onClick = {
                            navigator?.focusRowById("grid_density")
                            onSetGridDensity(GridDensity.SPACIOUS)
                        },
                        modifier = Modifier.testTag("density_spacious")
                    )
                }
            }
        }
    }
}

@Composable
internal fun LibraryPagesSettingsCard(
    settings: UserSettings,
    onSetShowHiddenGames: (Boolean) -> Unit,
    onSetShowAppsPage: (Boolean) -> Unit = {},
    onSetShowCloudPage: (Boolean) -> Unit,
    onSetShowTrophiesPage: (Boolean) -> Unit,
    onSetShowDownloadsPage: (Boolean) -> Unit = {}
) {
    SettingsCard(
        title = "Pages & Library Visibility",
        icon = {
            Icon(
                Icons.Default.Cloud,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        SettingsFlatSwitchRow(
            rowId = "show_hidden_games",
            title = "Show Hidden Games",
            subtitle = "Reveal games hidden from your library so you can play or unhide them.",
            checked = settings.showHiddenGames,
            onCheckedChange = onSetShowHiddenGames,
            switchTestTag = "settings_show_hidden_switch"
        )

        SettingsDivider()
        SettingsSubsectionHeader("Top-Bar Page Visibility")

        SettingsFlatSwitchRow(
            rowId = "show_apps_page",
            title = "Show Android Apps Page",
            subtitle = "Show the dedicated Apps tab in the top bar (hide if you prefer Home's Favorite Apps widget)",
            checked = settings.showAppsPage,
            onCheckedChange = onSetShowAppsPage,
            switchTestTag = "settings_show_apps_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Android,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )

        SettingsFlatSwitchRow(
            rowId = "show_cloud_page",
            title = stringResource(R.string.settings_show_cloud_title),
            subtitle = stringResource(R.string.settings_show_cloud_desc),
            checked = settings.showCloudPage,
            onCheckedChange = onSetShowCloudPage,
            switchTestTag = "settings_show_cloud_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )

        SettingsFlatSwitchRow(
            rowId = "show_trophies_page",
            title = stringResource(R.string.settings_show_trophies_title),
            subtitle = stringResource(R.string.settings_show_trophies_desc),
            checked = settings.showTrophiesPage,
            onCheckedChange = onSetShowTrophiesPage,
            switchTestTag = "settings_show_trophies_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )

        SettingsFlatSwitchRow(
            rowId = "show_downloads_page",
            title = "Show Downloads Page",
            subtitle = "Show the Downloads manager tab in the top bar (hide if you don't queue Cloud ROM downloads)",
            checked = settings.showDownloadsPage,
            onCheckedChange = onSetShowDownloadsPage,
            switchTestTag = "settings_show_downloads_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
        )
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
    onSetConsoleSoundPack: (ConsoleSoundPack) -> Unit = {},
    onSetSmoothRepeatScroll: (Boolean) -> Unit,
    onSetAnalogDeadzone: (Float) -> Unit
) {
    val navigator = LocalSettingsNavigator.current

    SettingsCard(
        title = "Controller, Haptics & Audio",
        icon = {
            Icon(
                Icons.Default.Gamepad,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        SettingsRowContainer(rowId = "button_layout") { isFocused, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_button_layout_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                    Text(
                        text = "Selecting Nintendo or AYN automatically swaps physical A/B signals for Confirm and Cancel.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_button_nintendo),
                        selected = settings.buttonLayout == FaceButtonLayout.NINTENDO,
                        isSubFocused = isFocused && settings.buttonLayout == FaceButtonLayout.NINTENDO,
                        onClick = {
                            navigator?.focusRowById("button_layout")
                            onSetButtonLayout(FaceButtonLayout.NINTENDO)
                        },
                        modifier = Modifier.testTag("button_layout_nintendo")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_button_ayn),
                        selected = settings.buttonLayout == FaceButtonLayout.AYN,
                        isSubFocused = isFocused && settings.buttonLayout == FaceButtonLayout.AYN,
                        onClick = {
                            navigator?.focusRowById("button_layout")
                            onSetButtonLayout(FaceButtonLayout.AYN)
                        },
                        modifier = Modifier.testTag("button_layout_ayn")
                    )
                    SettingsOptionPill(
                        label = stringResource(R.string.settings_button_xbox),
                        selected = settings.buttonLayout == FaceButtonLayout.XBOX,
                        isSubFocused = isFocused && settings.buttonLayout == FaceButtonLayout.XBOX,
                        onClick = {
                            navigator?.focusRowById("button_layout")
                            onSetButtonLayout(FaceButtonLayout.XBOX)
                        },
                        modifier = Modifier.testTag("button_layout_xbox")
                    )
                }
            }
        }

        SettingsFlatSwitchRow(
            rowId = "swap_ab_signals",
            title = stringResource(R.string.settings_swap_ab_signals_title),
            subtitle = stringResource(R.string.settings_swap_ab_signals_desc),
            checked = settings.swapPhysicalAbSignals,
            onCheckedChange = onSetSwapPhysicalAbSignals,
            switchTestTag = "settings_swap_ab_signals_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        SettingsDivider()

        // Analog Stick Deadzone Stepper (0.10 .. 0.45 in 0.05 increments)
        SettingsRowContainer(rowId = "analog_deadzone") { _, _, _ ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Left Stick Deadzone",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                    Text(
                        text = "Prevents stick drift while navigating consoles and posters (${(settings.analogDeadzone * 100).roundToInt()}%).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            navigator?.focusRowById("analog_deadzone")
                            val next = ((settings.analogDeadzone - 0.05f) * 20f).roundToInt() / 20f
                            onSetAnalogDeadzone(next.coerceIn(0.10f, 0.45f))
                        },
                        enabled = settings.analogDeadzone > 0.11f,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = SlateElevated,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("deadzone_minus_button")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease deadzone")
                    }
                    Text(
                        text = String.format(Locale.US, "%.2f", settings.analogDeadzone),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = SettingsAccent
                    )
                    FilledTonalIconButton(
                        onClick = {
                            navigator?.focusRowById("analog_deadzone")
                            val next = ((settings.analogDeadzone + 0.05f) * 20f).roundToInt() / 20f
                            onSetAnalogDeadzone(next.coerceIn(0.10f, 0.45f))
                        },
                        enabled = settings.analogDeadzone < 0.44f,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = SlateElevated,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("deadzone_plus_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase deadzone")
                    }
                }
            }
        }

        SettingsFlatSwitchRow(
            rowId = "smooth_repeat",
            title = "3-Stage Smooth Repeat Scroll",
            subtitle = "Hold D-pad or stick to ramp from 220ms hold to medium, then turbo scrolling.",
            checked = settings.smoothRepeatScroll,
            onCheckedChange = onSetSmoothRepeatScroll,
            switchTestTag = "settings_smooth_repeat_switch"
        )

        SettingsDivider()

        SettingsFlatSwitchRow(
            rowId = "focus_haptics",
            title = stringResource(R.string.settings_haptics_title),
            subtitle = "Rate-limited focus ticks, crisp confirm clicks, favorite pulse, and row-edge boundary thuds.",
            checked = settings.focusHapticsEnabled,
            onCheckedChange = onSetFocusHaptics,
            switchTestTag = "settings_haptics_switch"
        )

        SettingsFlatSwitchRow(
            rowId = "ui_sounds",
            title = "UI Navigation Sound Effects",
            subtitle = "Subtle handheld clicks when moving focus, launching games, or hitting grid edges.",
            checked = settings.uiSoundsEnabled,
            onCheckedChange = onSetUiSoundsEnabled,
            switchTestTag = "settings_ui_sounds_switch",
            leadingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        )

        SettingsRowContainer(rowId = "console_sound_pack") { isFocused, _, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = SettingsAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Console Sound Pack",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Text(
                            text = settings.effectiveSoundPack.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ConsoleSoundPack.entries.forEach { pack ->
                        val isSel = settings.effectiveSoundPack == pack
                        SettingsOptionPill(
                            label = pack.label,
                            selected = isSel,
                            isSubFocused = isFocused && isSel,
                            onClick = {
                                navigator?.focusRowById("console_sound_pack")
                                onSetConsoleSoundPack(pack)
                                if (pack != ConsoleSoundPack.OFF) {
                                    UiSoundEngine.play(UiSoundEffect.CONFIRM, enabled = true, packOverride = pack)
                                }
                            },
                            modifier = Modifier.testTag("sound_pack_${pack.id}")
                        )
                    }
                }
            }
        }

        SettingsDivider()

        // Opt-in Controller Input Tester (activates live gamepad diagram on Companion Deck)
        SideEffect {
            navigator?.registerAction("controller_tester", 0) {
                onToggleControllerTestCapturing(!isControllerTestCapturing)
            }
        }
        SettingsRowContainer(rowId = "controller_tester") { isFocused, _, _ ->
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
                        imageVector = Icons.Default.Gamepad,
                        contentDescription = null,
                        tint = if (isControllerTestCapturing) CloudEmerald else SettingsAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Controller Input Tester",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                        Text(
                            text = if (isControllerTestCapturing) {
                                "Capturing gamepad inputs live on the 2nd screen."
                            } else {
                                "Open the live button and analog stick diagnostic view on the companion screen."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                SettingsActionButton(
                    label = if (isControllerTestCapturing) "Stop Test" else "Start Test",
                    style = if (isControllerTestCapturing) SettingsActionButtonStyle.PRIMARY else SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused,
                    onClick = {
                        navigator?.focusRowById("controller_tester")
                        onToggleControllerTestCapturing(!isControllerTestCapturing)
                    },
                    modifier = Modifier.testTag("settings_controller_tester_button")
                )
            }
        }

        SettingsDivider()

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SettingsSubsectionHeader("Controller Shortcuts")
            Text(
                text = "• L2 / R2 (LT / RT): Switch Top-Level Pages   • L1 / R1: Sub-Tabs / Filters / A–Z Jump / Fast Scroll\n• Tap Y: Search   • Hold Y (400ms): Favorite Game / Pin App\n• Tap X: Context Action (Collections / Scan / Sort / Hide / Sync / Clear / Reset)   • Hold X: Swap Screens\n• Tap START: Quick Settings Blade   • Hold START: Game Quick Actions / Page Tools   • SELECT: Randomizer",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
