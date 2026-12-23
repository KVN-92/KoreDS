package com.example.feature.onboarding

import android.Manifest
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.StayPrimaryPortrait
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.storage.WorkspaceStatusSnapshot
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.OsThemeAccent
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.feature.cloud.CloudLibraryUiState
import com.example.feature.home.HomeHubPreset
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.system.AppRefreshRate
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Shared selectable onboarding card/row styled with KoreDS's Obsidian Glass focus language.
 */
@Composable
private fun OnboardingFocusTile(
    itemId: String,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalKoreOsTheme.current.accent,
    selected: Boolean = false,
    testTag: String? = null,
    content: @Composable () -> Unit
) {
    val isFocused = isControllerMode && focusedItemId == itemId
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        selected -> accent.copy(alpha = 0.17f)
        isFocused -> accent.copy(alpha = 0.11f)
        else -> Color.White.copy(alpha = 0.045f)
    }
    Surface(
        shape = shape,
        color = bgColor,
        modifier = modifier
            .koreConsoleFocusHalo(
                focused = isFocused,
                shape = shape,
                accentColor = accent,
                borderWidth = 2.dp,
                focusedScale = 1.015f,
                restingBorderColor = if (selected) accent.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.10f),
                restingBorderWidth = 1.dp,
                enableShimmer = false
            )
            .clip(shape)
            .clickable(onClick = onSelect)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        content()
    }
}

@Composable
private fun OnboardingToggleRow(
    itemId: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String? = null
) {
    val accent = LocalKoreOsTheme.current.accent
    OnboardingFocusTile(
        itemId = itemId,
        focusedItemId = focusedItemId,
        isControllerMode = isControllerMode,
        selected = checked,
        onSelect = { onToggle(!checked) },
        testTag = testTag,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (checked) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) accent else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF060910),
                    checkedTrackColor = accent,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
                )
            )
        }
    }
}

@Composable
private fun OnboardingStatusChip(
    label: String,
    accent: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

// ── Step 1: Welcome ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingWelcomeContent(
    isRerunFromSettings: Boolean,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onStart: () -> Unit,
    onSkipOrExit: () -> Unit
) {
    val accent = LocalKoreOsTheme.current.accent
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.10f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.SportsEsports,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(38.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Welcome home, player",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Let's make KoreDS feel like your own handheld console. This quick 8-step setup takes about two minutes — and everything stays privately on your device.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 560.dp)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OnboardingStatusChip("Controller & Touch Ready", accent, Icons.Default.Gamepad)
            OnboardingStatusChip("Dual-Screen Friendly", CloudEmerald, Icons.Default.StayPrimaryPortrait)
            OnboardingStatusChip("Private • On-Device Only", HardcoreGold, Icons.Default.Security)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color(0xFF060910)
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier
                    .koreConsoleFocusHalo(
                        focused = isControllerMode && focusedItemId == "welcome_start",
                        shape = RoundedCornerShape(14.dp),
                        accentColor = accent,
                        borderWidth = 2.dp,
                        enableShimmer = false
                    )
                    .testTag("onboarding_start_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Let's Get Started",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedButton(
                onClick = onSkipOrExit,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier
                    .koreConsoleFocusHalo(
                        focused = isControllerMode && focusedItemId == "welcome_skip",
                        shape = RoundedCornerShape(14.dp),
                        accentColor = accent,
                        borderWidth = 2.dp,
                        enableShimmer = false
                    )
                    .testTag("onboarding_skip_button")
            ) {
                Text(
                    text = if (isRerunFromSettings) "Back to Settings" else "Skip Setup",
                    color = TextSecondary,
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

// ── Step 2: Controls & Feel ──

@Composable
internal fun OnboardingControlsContent(
    settings: UserSettings,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onSelectLayout: (FaceButtonLayout) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetUiSounds: (Boolean) -> Unit
) {
    val accent = LocalKoreOsTheme.current.accent
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val options = listOf(
            Triple(FaceButtonLayout.NINTENDO, "Nintendo", "A confirms (right) • B goes back (bottom)"),
            Triple(FaceButtonLayout.AYN, "AYN Handheld", "Matches Thor & Odin • A confirms • B back"),
            Triple(FaceButtonLayout.XBOX, "Xbox / PC", "A confirms (bottom) • B goes back (right)")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            options.forEach { (layout, title, desc) ->
                val itemId = "layout_${layout.name.lowercase()}"
                val selected = settings.buttonLayout == layout
                OnboardingFocusTile(
                    itemId = itemId,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    selected = selected,
                    onSelect = { onSelectLayout(layout) },
                    testTag = "onboarding_layout_${layout.name.lowercase()}",
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Gamepad,
                                contentDescription = null,
                                tint = if (selected) accent else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = CloudEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        val liveMappingHint = if (settings.buttonLayout.isNintendoLike) {
            "Live now: Right button (A) confirms • Bottom button (B) goes back."
        } else {
            "Live now: Bottom button (A) confirms • Right button (B) goes back."
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CloudEmerald.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = liveMappingHint,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = CloudEmerald,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        OnboardingToggleRow(
            itemId = "toggle_haptics",
            icon = Icons.Default.Vibration,
            title = "Haptic Feedback",
            subtitle = "Gentle vibration ticks as you move across games and menus.",
            checked = settings.focusHapticsEnabled,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetHaptics,
            testTag = "onboarding_toggle_haptics"
        )

        OnboardingToggleRow(
            itemId = "toggle_sounds",
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            title = "UI Click Sounds",
            subtitle = "Soft console-like chimes when selecting items and switching pages.",
            checked = settings.uiSoundsEnabled,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetUiSounds,
            testTag = "onboarding_toggle_sounds"
        )
    }
}

// ── Step 3: Display & Theme ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingDisplayThemeContent(
    settings: UserSettings,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetRefreshRate: (AppRefreshRate) -> Unit,
    onSetPerPageThemes: (Boolean) -> Unit,
    onSetOsAccent: (OsThemeAccent) -> Unit,
    onSetBackdrop: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Screen Setup",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(DisplayMode.AUTO, "display_auto", "Auto (Best)"),
                Triple(DisplayMode.DUAL_SCREEN, "display_dual", "Dual-Screen"),
                Triple(DisplayMode.SINGLE_SCREEN, "display_single", "Single-Screen")
            ).forEach { (mode, itemId, label) ->
                OnboardingFocusTile(
                    itemId = itemId,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    selected = settings.displayMode == mode,
                    onSelect = { onSetDisplayMode(mode) },
                    testTag = "onboarding_$itemId",
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
            }
        }

        Text(
            text = "Menu Smoothness",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(AppRefreshRate.HZ_30, "refresh_30", "30 Hz Saver"),
                Triple(AppRefreshRate.HZ_60, "refresh_60", "60 Hz Balanced"),
                Triple(AppRefreshRate.HZ_120, "refresh_120", "120 Hz Smooth")
            ).forEach { (rate, itemId, label) ->
                OnboardingFocusTile(
                    itemId = itemId,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    selected = settings.appRefreshRate == rate,
                    onSelect = { onSetRefreshRate(rate) },
                    testTag = "onboarding_$itemId",
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
            }
        }

        OnboardingToggleRow(
            itemId = "toggle_per_page_themes",
            icon = Icons.Default.Palette,
            title = "Per-Page Colored Themes",
            subtitle = "Each page glows with its own signature color so you always know where you are.",
            checked = settings.perPageThemesEnabled,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetPerPageThemes,
            testTag = "onboarding_toggle_per_page_themes"
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OsThemeAccent.entries.forEach { entry ->
                val swatch = Color(entry.colorHex)
                val selected = settings.osThemeAccent == entry
                OnboardingFocusTile(
                    itemId = "accent_${entry.id}",
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    accent = swatch,
                    selected = selected,
                    onSelect = { onSetOsAccent(entry) },
                    testTag = "onboarding_accent_${entry.id}"
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                        Text(
                            text = entry.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) TextPrimary else TextSecondary
                        )
                    }
                }
            }
        }

        OnboardingToggleRow(
            itemId = "toggle_backdrop",
            icon = Icons.Default.BlurOn,
            title = "Live Atmospheric Backdrop",
            subtitle = "Softly blurs focused game artwork behind frosted dark glass cards.",
            checked = settings.atmosphericBackdropEnabled,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetBackdrop,
            testTag = "onboarding_toggle_backdrop"
        )
    }
}

// ── Step 4: Permissions (Plain English, zero Android constants) ──

@Composable
internal fun OnboardingPermissionsContent(
    permissionState: SystemPermissionState,
    isDualScreenActive: Boolean,
    showMorePermissions: Boolean,
    permissionsManager: SystemPermissionsManager,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onToggleMorePermissions: () -> Unit,
    onLaunchSystemIntent: (Intent) -> Unit,
    onRequestRuntimePermission: (String) -> Unit
) {
    val essentialGranted = OnboardingGuideCatalog.countEssentialGranted(permissionState, isDualScreenActive)
    val essentialTotal = OnboardingGuideCatalog.essentialCount(isDualScreenActive)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Warm privacy promise + live essential counter
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CloudEmerald.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = CloudEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Everything stays 100% on your device. No account or data upload required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                OnboardingStatusChip(
                    label = "$essentialGranted / $essentialTotal Ready",
                    accent = if (essentialGranted == essentialTotal) CloudEmerald else HardcoreGold
                )
            }
        }

        Text(
            text = "Essential for KoreDS",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextPrimary
        )

        OnboardingPermissionRow(
            itemId = "perm_storage",
            icon = Icons.Default.FolderOpen,
            title = "Access Your Game Folders",
            description = "Lets KoreDS discover your games and save boxart on internal storage or MicroSD.",
            granted = permissionState.hasAllFilesAccess,
            isEssential = true,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_perm_storage",
            onGrant = { onLaunchSystemIntent(permissionsManager.createAllFilesIntent()) }
        )

        if (isDualScreenActive) {
            OnboardingPermissionRow(
                itemId = "perm_overlay",
                icon = Icons.Default.Layers,
                title = "Keep Your Second Screen Alive",
                description = "Shows the touch Game Companion during play and restores both screens smoothly.",
                granted = permissionState.canDrawOverlays,
                isEssential = true,
                focusedItemId = focusedItemId,
                isControllerMode = isControllerMode,
                testTag = "onboarding_perm_overlay",
                onGrant = { onLaunchSystemIntent(permissionsManager.createOverlayPermissionIntent()) }
            )
        }

        OnboardingPermissionRow(
            itemId = "perm_home",
            icon = Icons.Default.Home,
            title = "Make KoreDS Your Home Screen",
            description = "Pressing Home always brings back KoreDS and restores your second screen.",
            granted = permissionState.isDefaultHome,
            grantedLabel = "Active Home",
            isEssential = true,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_perm_home",
            onGrant = { onLaunchSystemIntent(permissionsManager.createRequestHomeRoleIntent()) }
        )

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Recommended Extras",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary
        )

        OnboardingPermissionRow(
            itemId = "perm_usage",
            icon = Icons.Default.Timer,
            title = "Track Your Playtime",
            description = "Logs hours played in your emulators for Recently Played and favorites.",
            granted = permissionState.hasUsageStatsAccess,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_perm_usage",
            onGrant = { onLaunchSystemIntent(permissionsManager.createUsageAccessIntent()) }
        )

        OnboardingPermissionRow(
            itemId = "perm_brightness",
            icon = Icons.Default.Brightness6,
            title = "Quick Brightness Control",
            description = "Lets the Quick Settings Blade adjust screen brightness right inside KoreDS.",
            granted = permissionState.canWriteSystemSettings,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_perm_brightness",
            onGrant = { onLaunchSystemIntent(permissionsManager.createWriteSettingsIntent()) }
        )

        OnboardingPermissionRow(
            itemId = "perm_notifications",
            icon = Icons.Default.Notifications,
            title = "Download & Update Alerts",
            description = "Shows quiet progress alerts for artwork scraping, downloads, and updates.",
            granted = permissionState.hasNotificationPermission,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_perm_notifications",
            onGrant = {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    onRequestRuntimePermission(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onLaunchSystemIntent(permissionsManager.createNotificationSettingsIntent())
                }
            }
        )

        OnboardingPermissionRow(
            itemId = "perm_updates",
            icon = Icons.Default.SystemUpdateAlt,
            title = "One-Tap App Updates",
            description = "Lets you install new official KoreDS releases directly from inside the app.",
            granted = permissionState.canInstallUnknownApps,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_perm_updates",
            onGrant = { onLaunchSystemIntent(permissionsManager.createInstallUnknownAppsIntent()) }
        )

        // Collapsible More Optional Permissions
        OnboardingFocusTile(
            itemId = "more_permissions",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onSelect = onToggleMorePermissions,
            testTag = "onboarding_more_permissions_toggle",
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showMorePermissions) "Hide Optional Permissions" else "More Optional Permissions (7)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = LocalKoreOsTheme.current.accent
                )
                Icon(
                    imageVector = if (showMorePermissions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = LocalKoreOsTheme.current.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showMorePermissions,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OnboardingPermissionRow(
                    itemId = "perm_battery",
                    icon = Icons.Default.BatteryChargingFull,
                    title = "Background Download Freedom",
                    description = "Keeps big downloads running smoothly even when the lid closes.",
                    granted = permissionState.isIgnoringBatteryOptimizations,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    onGrant = { onLaunchSystemIntent(permissionsManager.createBatteryExemptionIntent()) }
                )
                OnboardingPermissionRow(
                    itemId = "perm_bluetooth",
                    icon = Icons.Default.Bluetooth,
                    title = "Bluetooth Controller Battery",
                    description = "Shows connected wireless controllers and battery status in the Blade.",
                    granted = permissionState.hasBluetoothConnect,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    onGrant = {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            onRequestRuntimePermission(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            onLaunchSystemIntent(permissionsManager.createBluetoothSettingsIntent())
                        }
                    }
                )
                OnboardingPermissionRow(
                    itemId = "perm_location",
                    icon = Icons.Default.LocationOn,
                    title = "Home Weather Location",
                    description = "Rough area only — fills in local weather on the Home widget.",
                    granted = permissionState.hasCoarseLocationPermission,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    onGrant = { onRequestRuntimePermission(Manifest.permission.ACCESS_COARSE_LOCATION) }
                )
                OnboardingPermissionRow(
                    itemId = "perm_calendar",
                    icon = Icons.Default.CalendarMonth,
                    title = "Calendar Events & Reminders",
                    description = "Read-only preview of upcoming events inside your Home Calendar widget.",
                    granted = permissionState.hasReadCalendarPermission,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    onGrant = { onRequestRuntimePermission(Manifest.permission.READ_CALENDAR) }
                )
                OnboardingPermissionRow(
                    itemId = "perm_mic",
                    icon = Icons.Default.Mic,
                    title = "Voice Search Microphone",
                    description = "Speak a game title instead of typing on a compact keyboard.",
                    granted = permissionState.hasRecordAudioPermission,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    onGrant = { onRequestRuntimePermission(Manifest.permission.RECORD_AUDIO) }
                )
                OnboardingPermissionRow(
                    itemId = "perm_dnd",
                    icon = Icons.Default.DoNotDisturbOn,
                    title = "Auto Gaming Do Not Disturb",
                    description = "Optionally silences pop-ups while you're in a game.",
                    granted = permissionState.hasDndPolicyAccess,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    onGrant = { onLaunchSystemIntent(permissionsManager.createDndAccessIntent()) }
                )
                OnboardingPermissionRow(
                    itemId = "perm_media",
                    icon = Icons.Default.Notifications,
                    title = "Media Controls & Alert Ticker",
                    description = "Shows now-playing music controls and recent alerts in the Blade.",
                    granted = permissionState.hasNotificationListenerAccess,
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    onGrant = { onLaunchSystemIntent(permissionsManager.createNotificationListenerIntent()) }
                )
            }
        }

        if (essentialGranted < essentialTotal) {
            Text(
                text = "No pressure — if you'd rather do this later, tap Set Up Later below and enable them anytime in Settings → Permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun OnboardingPermissionRow(
    itemId: String,
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onGrant: () -> Unit,
    grantedLabel: String = "Granted ✓",
    isEssential: Boolean = false,
    testTag: String? = null
) {
    val accent = if (granted) CloudEmerald else if (isEssential) HardcoreGold else LocalKoreOsTheme.current.accent
    OnboardingFocusTile(
        itemId = itemId,
        focusedItemId = focusedItemId,
        isControllerMode = isControllerMode,
        selected = granted,
        accent = accent,
        onSelect = { if (!granted) onGrant() },
        testTag = testTag,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (granted) {
                OnboardingStatusChip(grantedLabel, CloudEmerald, Icons.Default.CheckCircle)
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = "Allow",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

// ── Step 5: Game Folders & Emulators (SAF-Only, zero raw paths) ──

@Composable
internal fun OnboardingFoldersEmulatorsContent(
    settings: UserSettings,
    workspaceStatus: WorkspaceStatusSnapshot,
    installedEmulatorCount: Int,
    detectedCoreCount: Int,
    isScanningEmulators: Boolean,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onPickWorkspaceFolder: () -> Unit,
    onCreateConsoleFolders: () -> Unit,
    onPickMicroSdFolder: () -> Unit,
    onRescanEmulators: () -> Unit,
    obtainiumPackVersionTag: String = "v9.0.0",
    onOpenObtainiumPack: () -> Unit = {}
) {
    val accent = LocalKoreOsTheme.current.accent
    val workspaceLabel = when {
        workspaceStatus.workspaceRootExists && settings.useCustomRomsPath -> "Custom Workspace Ready"
        workspaceStatus.workspaceRootExists -> "Workspace Folder Ready"
        else -> "Default Location Selected"
    }
    val sdLabel = if (settings.useSecondaryRomsPath && settings.secondaryRomsPath.isNotBlank()) {
        "MicroSD Linked ✓"
    } else {
        "Not Linked (Optional)"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OnboardingActionTile(
            itemId = "pick_workspace",
            icon = Icons.Default.FolderOpen,
            title = "Pick Game Workspace Folder",
            subtitle = "Choose where your games, boxart, and backups live using Android's folder picker.",
            badgeText = workspaceLabel,
            badgeAccent = if (workspaceStatus.workspaceRootExists) CloudEmerald else accent,
            buttonText = "Choose Folder",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_pick_workspace_button",
            onClick = onPickWorkspaceFolder
        )

        OnboardingActionTile(
            itemId = "create_folders",
            icon = Icons.Default.CreateNewFolder,
            title = "Create Standard Console Folders",
            subtitle = "Builds neat folders for SNES, GBA, PS2, 3DS, and more without touching existing files.",
            badgeText = if (workspaceStatus.romsDirReady) "Folders Ready ✓" else "One-Tap Setup",
            badgeAccent = if (workspaceStatus.romsDirReady) CloudEmerald else HardcoreGold,
            buttonText = "Create Folders",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_create_folders_button",
            onClick = onCreateConsoleFolders
        )

        OnboardingActionTile(
            itemId = "pick_sd",
            icon = Icons.Default.SdStorage,
            title = "Add MicroSD ROMs Folder",
            subtitle = "Keep extra games on a memory card and scan both places together automatically.",
            badgeText = sdLabel,
            badgeAccent = if (settings.useSecondaryRomsPath) CloudEmerald else TextMuted,
            buttonText = if (settings.useSecondaryRomsPath) "Change Card" else "Add Folder",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_pick_sd_button",
            onClick = onPickMicroSdFolder
        )

        OnboardingActionTile(
            itemId = "rescan_emulators",
            icon = Icons.Default.Memory,
            title = "Installed Emulators & Cores",
            subtitle = "Found $installedEmulatorCount emulator(s) and $detectedCoreCount RetroArch core(s) ready to launch.",
            badgeText = if (isScanningEmulators) "Scanning..." else "$installedEmulatorCount Ready",
            badgeAccent = if (installedEmulatorCount > 0) CloudEmerald else HardcoreGold,
            buttonText = if (isScanningEmulators) "Scanning" else "Rescan",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_rescan_emulators_button",
            onClick = onRescanEmulators
        )

        OnboardingActionTile(
            itemId = "obtainium_pack",
            icon = Icons.Default.Download,
            title = "Get Safe Emulators (Obtainium Pack)",
            subtitle = "Need emulators? Browse safe, popular sideload builds curated by RJNY/Obtainium-Emulation-Pack ($obtainiumPackVersionTag).",
            badgeText = "Pack $obtainiumPackVersionTag",
            badgeAccent = accent,
            buttonText = "Open Pack",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_obtainium_pack_button",
            onClick = onOpenObtainiumPack
        )

        Text(
            text = "Don't worry if your folders are empty yet — we'll scan for games and emulators quietly in the background when you enter KoreDS.",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
private fun OnboardingActionTile(
    itemId: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    badgeAccent: Color,
    buttonText: String,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val accent = LocalKoreOsTheme.current.accent
    OnboardingFocusTile(
        itemId = itemId,
        focusedItemId = focusedItemId,
        isControllerMode = isControllerMode,
        onSelect = onClick,
        testTag = testTag,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = badgeAccent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                    color = TextSecondary
                )
                OnboardingStatusChip(badgeText, badgeAccent)
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
            ) {
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
    }
}

// ── Step 6: Home Hub & Pages ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingHomePagesContent(
    settings: UserSettings,
    useTransparentCards: Boolean,
    selectedPreset: HomeHubPreset,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onApplyPreset: (HomeHubPreset) -> Unit,
    onSetTransparentCards: (Boolean) -> Unit,
    onSetShowAppsPage: (Boolean) -> Unit,
    onSetShowCloudPage: (Boolean) -> Unit,
    onSetShowTrophiesPage: (Boolean) -> Unit,
    onSetShowDownloadsPage: (Boolean) -> Unit
) {
    val accent = LocalKoreOsTheme.current.accent
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Home Hub Starting Layout",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HomeHubPreset.entries.forEach { preset ->
                val isSelected = selectedPreset == preset
                OnboardingFocusTile(
                    itemId = "preset_${preset.id}",
                    focusedItemId = focusedItemId,
                    isControllerMode = isControllerMode,
                    selected = isSelected,
                    onSelect = { onApplyPreset(preset) },
                    testTag = "onboarding_preset_${preset.id.lowercase()}"
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.DashboardCustomize,
                            contentDescription = null,
                            tint = if (isSelected) CloudEmerald else accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        OnboardingToggleRow(
            itemId = "toggle_glass_cards",
            icon = Icons.Default.Layers,
            title = "Translucent Glass Cards",
            subtitle = "Frosted Obsidian glass widgets that let your artwork glow softly behind them.",
            checked = useTransparentCards,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetTransparentCards,
            testTag = "onboarding_toggle_glass_cards"
        )

        Text(
            text = "Top-Bar Pages",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary
        )

        OnboardingToggleRow(
            itemId = "page_apps",
            icon = Icons.Default.Android,
            title = "Android Apps Page",
            subtitle = "Browse all your Android games & apps with an A–Z jump bar.",
            checked = settings.showAppsPage,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetShowAppsPage
        )
        OnboardingToggleRow(
            itemId = "page_cloud",
            icon = Icons.Default.Cloud,
            title = "Cloud Library Page (RomM)",
            subtitle = "Browse and download games directly from your personal server.",
            checked = settings.showCloudPage,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetShowCloudPage
        )
        OnboardingToggleRow(
            itemId = "page_trophies",
            icon = Icons.Default.EmojiEvents,
            title = "Trophies Page (RetroAchievements)",
            subtitle = "Track classic game achievements, mastery, and recent unlocks.",
            checked = settings.showTrophiesPage,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetShowTrophiesPage
        )
        OnboardingToggleRow(
            itemId = "page_downloads",
            icon = Icons.Default.Download,
            title = "Downloads Page",
            subtitle = "See active and completed cloud ROM downloads.",
            checked = settings.showDownloadsPage,
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            onToggle = onSetShowDownloadsPage
        )
    }
}

// ── Step 7: Optional Accounts ──

@Composable
internal fun OnboardingAccountsContent(
    settings: UserSettings,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onOpenRommModal: () -> Unit,
    onOpenRaModal: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Both services are completely optional. You can skip this step now and link them anytime from the Cloud or Trophies tabs.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        OnboardingActionTile(
            itemId = "connect_romm",
            icon = Icons.Default.Cloud,
            title = "RomM Cloud Library",
            subtitle = "Browse your personal game server over Wi-Fi and download games straight to your handheld.",
            badgeText = if (settings.isRommConfigured) "Connected ✓" else "Optional • Not Linked",
            badgeAccent = if (settings.isRommConfigured) CloudEmerald else TextMuted,
            buttonText = if (settings.isRommConfigured) "Manage" else "Sign In",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_connect_romm_button",
            onClick = onOpenRommModal
        )

        OnboardingActionTile(
            itemId = "connect_ra",
            icon = Icons.Default.EmojiEvents,
            title = "RetroAchievements",
            subtitle = "Earn classic retro trophies, view live achievement checklists, and track your rank.",
            badgeText = if (settings.isRaConfigured) "Connected (${settings.raUsername}) ✓" else "Optional • Not Linked",
            badgeAccent = if (settings.isRaConfigured) CloudEmerald else HardcoreGold,
            buttonText = if (settings.isRaConfigured) "Update" else "Sign In",
            focusedItemId = focusedItemId,
            isControllerMode = isControllerMode,
            testTag = "onboarding_connect_ra_button",
            onClick = onOpenRaModal
        )
    }
}

// ── Step 8: Ready to Play ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingReadyContent(
    settings: UserSettings,
    permissionState: SystemPermissionState,
    isDualScreenActive: Boolean,
    selectedPreset: HomeHubPreset,
    installedEmulatorCount: Int,
    focusedItemId: String?,
    isControllerMode: Boolean,
    onFinish: () -> Unit
) {
    val accent = LocalKoreOsTheme.current.accent
    val essGranted = OnboardingGuideCatalog.countEssentialGranted(permissionState, isDualScreenActive)
    val essTotal = OnboardingGuideCatalog.essentialCount(isDualScreenActive)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(CloudEmerald.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = CloudEmerald,
                modifier = Modifier.size(36.dp)
            )
        }

        Text(
            text = "KoreDS is ready for action!",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OnboardingStatusChip(
                label = "Buttons: ${settings.buttonLayout.name.lowercase().replaceFirstChar { it.uppercase() }}",
                accent = accent,
                icon = Icons.Default.Gamepad
            )
            OnboardingStatusChip(
                label = "Display: ${settings.displayMode.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }}",
                accent = accent,
                icon = Icons.Default.StayPrimaryPortrait
            )
            OnboardingStatusChip(
                label = "Refresh: ${settings.appRefreshRate.label}",
                accent = accent,
                icon = Icons.Default.Speed
            )
            OnboardingStatusChip(
                label = "Essential: $essGranted / $essTotal",
                accent = if (essGranted == essTotal) CloudEmerald else HardcoreGold,
                icon = Icons.Default.Security
            )
            OnboardingStatusChip(
                label = "Emulators: $installedEmulatorCount",
                accent = CloudEmerald,
                icon = Icons.Default.Memory
            )
            OnboardingStatusChip(
                label = "Home: ${selectedPreset.label}",
                accent = accent,
                icon = Icons.Default.DashboardCustomize
            )
            if (settings.isRommConfigured) {
                OnboardingStatusChip("RomM Connected", CloudEmerald, Icons.Default.Cloud)
            }
            if (settings.isRaConfigured) {
                OnboardingStatusChip("RA Connected", HardcoreGold, Icons.Default.EmojiEvents)
            }
        }

        Text(
            text = "When you jump in, KoreDS will quietly scan your games and emulators in the background. You can revisit this wizard anytime in Settings → Updates & About.",
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 520.dp)
        )

        Button(
            onClick = onFinish,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = Color(0xFF060910)
            ),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 13.dp),
            modifier = Modifier
                .koreConsoleFocusHalo(
                    focused = isControllerMode && focusedItemId == "finish_enter",
                    shape = RoundedCornerShape(14.dp),
                    accentColor = accent,
                    borderWidth = 2.dp,
                    enableShimmer = false
                )
                .testTag("onboarding_finish_button")
        ) {
            Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Enter KoreDS",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    }
}

// ── Inline Account Sign-In Modals ──

/**
 * In-window frosted scrim overlay that keeps onboarding modals inside the active screen host
 * (preserving Immersion Mode, dual-screen focus, and Robolectric idle stability).
 */
@Composable
internal fun OnboardingInlineModalScrim(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val scrimInteractionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KoreConsoleTokens.DeepScrim.copy(alpha = 0.76f))
                .clickable(
                    interactionSource = scrimInteractionSource,
                    indication = null,
                    onClick = onDismiss
                )
        )
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            content()
        }
    }
}

@Composable
internal fun OnboardingRommLoginDialog(
    settings: UserSettings,
    cloudState: CloudLibraryUiState,
    onLogin: (baseUrl: String, authMode: RommAuthMode, username: String, password: String, apiToken: String) -> Unit,
    onSetTextEditing: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalKoreOsTheme.current.accent
    var serverUrl by remember { mutableStateOf(settings.rommBaseUrl) }
    var authMode by remember { mutableStateOf(settings.rommAuthMode) }
    var username by remember { mutableStateOf(settings.rommUsername) }
    var password by remember { mutableStateOf("") }
    var apiToken by remember { mutableStateOf(settings.rommApiToken) }
    var showSecret by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onSetTextEditing(true)
        onDispose { onSetTextEditing(false) }
    }

    OnboardingInlineModalScrim(onDismiss = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0F1624),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_romm_login_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Cloud, contentDescription = null, tint = accent)
                    Text(
                        text = "Connect RomM Server",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RommAuthMode.OAUTH to "Username / Pass", RommAuthMode.API_TOKEN to "API Token").forEach { (mode, label) ->
                        val active = authMode == mode
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (active) accent else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.clickable { authMode = mode }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) TextPrimary else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                val tfColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = accent,
                    unfocusedLabelColor = TextSecondary
                )

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server Address") },
                    placeholder = { Text("http://192.168.1.50:8080") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (authMode == RommAuthMode.OAUTH) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Username") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showSecret = !showSecret }) {
                                Icon(
                                    imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle visibility",
                                    tint = TextSecondary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = apiToken,
                        onValueChange = { apiToken = it },
                        label = { Text("API Token") },
                        singleLine = true,
                        visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showSecret = !showSecret }) {
                                Icon(
                                    imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle visibility",
                                    tint = TextSecondary
                                )
                            }
                        },
                        colors = tfColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!cloudState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = cloudState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }
                    Button(
                        enabled = !cloudState.isLoading,
                        onClick = { onLogin(serverUrl, authMode, username, password, apiToken) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF060910))
                    ) {
                        if (cloudState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF060910))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(if (settings.isRommConfigured) "Reconnect" else "Connect", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun OnboardingRaLoginDialog(
    settings: UserSettings,
    raState: RetroAchievementsUiState,
    onSaveAndSync: (username: String, apiKey: String) -> Unit,
    onSetTextEditing: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = HardcoreGold
    var username by remember { mutableStateOf(settings.raUsername) }
    var apiKey by remember { mutableStateOf(settings.raApiKey) }
    var showKey by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onSetTextEditing(true)
        onDispose { onSetTextEditing(false) }
    }

    OnboardingInlineModalScrim(onDismiss = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0F1624),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_ra_login_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = accent)
                    Text(
                        text = "Connect RetroAchievements",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                val tfColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = accent,
                    unfocusedLabelColor = TextSecondary
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Web API Key") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = TextSecondary
                            )
                        }
                    },
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!raState.errorMessage.isNullOrBlank()) {
                    Text(
                        text = raState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Close")
                    }
                    Button(
                        enabled = !raState.isLoading,
                        onClick = { onSaveAndSync(username, apiKey) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF060910))
                    ) {
                        if (raState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF060910))
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(if (settings.isRaConfigured) "Sync Again" else "Connect", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
