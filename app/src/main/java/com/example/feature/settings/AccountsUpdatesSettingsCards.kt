package com.example.feature.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.di.InlineCardFeedback
import com.example.core.util.KoreFormatters
import com.example.data.local.DEFAULT_GITHUB_REPO
import com.example.data.local.UserSettings
import com.example.data.remote.ApkInstallPreflight
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.GitHubReleaseInfo
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.UpdateCheckState
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import java.io.File
import kotlin.math.roundToInt

private enum class MorphUpdatePhase {
    DOWNLOAD,
    DOWNLOADING,
    INSTALL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GitHubUpdatesSettingsCard(
    settings: UserSettings,
    updateCheckState: UpdateCheckState,
    apkDownloadState: ApkUpdateDownloadState,
    onSetIncludePreReleases: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onScanForUpdates: () -> Unit,
    onStartDownload: (GitHubReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onPrepareInstall: (GitHubReleaseInfo) -> Unit,
    inlineFeedback: InlineCardFeedback? = null
) {
    val context = LocalContext.current
    val installedKeyId = remember(context) {
        GitHubUpdateClient.getInstalledSigningKeyShortId(context)
    }
    val navigator = LocalSettingsNavigator.current
    val isChecking = updateCheckState is UpdateCheckState.Checking
    val availableRelease = (updateCheckState as? UpdateCheckState.UpdateAvailable)?.release
    val hasUpdateAvailable = availableRelease != null

    val downloadingState = (apkDownloadState as? ApkUpdateDownloadState.Downloading)
        ?.takeIf { availableRelease != null && it.tagName == availableRelease.tagName }
    val readyState = (apkDownloadState as? ApkUpdateDownloadState.ReadyToInstall)
        ?.takeIf { availableRelease != null && it.tagName == availableRelease.tagName }
    val downloadError = (apkDownloadState as? ApkUpdateDownloadState.Error)?.message

    var installError by remember(availableRelease?.tagName) { mutableStateOf<String?>(null) }
    var hasSignatureMismatch by remember(availableRelease?.tagName) { mutableStateOf(false) }

    fun launchSystemApkInstaller(
        release: GitHubReleaseInfo,
        apkPath: String,
        bypassSignatureWarning: Boolean = false
    ) {
        val file = File(apkPath)
        if (!file.exists()) {
            installError = "Downloaded APK file is missing. Press Download to fetch it again."
            hasSignatureMismatch = false
            return
        }
        when (val preflight = GitHubUpdateClient.inspectDownloadedApk(context, file)) {
            is ApkInstallPreflight.InvalidOrIncompatible -> {
                installError = preflight.message
                hasSignatureMismatch = false
                return
            }
            is ApkInstallPreflight.SignatureMismatch -> {
                hasSignatureMismatch = true
                installError = preflight.message
                if (!bypassSignatureWarning) return
            }
            is ApkInstallPreflight.Compatible -> {
                hasSignatureMismatch = false
                installError = null
            }
        }
        onPrepareInstall(release)
        runCatching {
            val installIntent = GitHubUpdateClient.createInstallApkIntent(context, file)
            context.startActivity(installIntent)
        }.onFailure { err ->
            installError = "Could not open Android APK installer: ${err.localizedMessage}"
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val release = availableRelease ?: return@rememberLauncherForActivityResult
        val ready = readyState ?: return@rememberLauncherForActivityResult
        if (GitHubUpdateClient.canInstallPackages(context)) {
            launchSystemApkInstaller(release, ready.apkFilePath)
        }
    }

    fun triggerInstallAction(bypassSignatureWarning: Boolean = false) {
        val release = availableRelease ?: return
        val ready = readyState ?: return
        if (!GitHubUpdateClient.canInstallPackages(context)) {
            installError = "Allow KoreDS to install updates in Android Settings, then return here."
            runCatching {
                unknownSourcesLauncher.launch(GitHubUpdateClient.createUnknownSourcesSettingsIntent(context))
            }.onFailure {
                runCatching {
                    context.startActivity(
                        GitHubUpdateClient.createUnknownSourcesSettingsIntent(context)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            return
        }
        launchSystemApkInstaller(release, ready.apkFilePath, bypassSignatureWarning = bypassSignatureWarning)
    }

    // Light haptic confirmation when download finishes and button morphs to Install
    LaunchedEffect(readyState?.apkFilePath) {
        if (readyState != null) {
            HapticHelper.performConfirmClick(context, settings.focusHapticsEnabled)
        }
    }

    val primaryUpdateAction: () -> Unit = {
        val release = availableRelease
        when {
            release == null -> Unit
            readyState != null -> triggerInstallAction(bypassSignatureWarning = hasSignatureMismatch)
            downloadingState != null -> Unit
            else -> {
                installError = null
                hasSignatureMismatch = false
                onStartDownload(release)
            }
        }
    }

    SettingsCard(
        title = stringResource(R.string.settings_section_updates),
        subtitle = "Linked to GitHub Releases ($DEFAULT_GITHUB_REPO)",
        icon = {
            Icon(
                Icons.Default.SystemUpdateAlt,
                contentDescription = null,
                tint = SettingsAccent
            )
        },
        trailing = {
            when (updateCheckState) {
                is UpdateCheckState.Checking -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = SettingsAccent
                    )
                }
                is UpdateCheckState.UpToDate -> {
                    SettingsStatusBadge(text = "UP TO DATE", accent = CloudEmerald)
                }
                is UpdateCheckState.UpdateAvailable -> {
                    SettingsStatusBadge(text = "UPDATE: ${updateCheckState.release.tagName}", accent = HardcoreGold)
                }
                else -> Unit
            }
        }
    ) {
        Text(
            text = buildString {
                append("Installed Build: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                if (installedKeyId.isNotBlank()) {
                    append(" • Key $installedKeyId")
                }
            },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = SettingsAccent,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        SettingsFlatSwitchRow(
            rowId = "github_prereleases",
            title = stringResource(R.string.settings_github_prerelease_title),
            subtitle = stringResource(R.string.settings_github_prerelease_desc),
            checked = settings.includePreReleases,
            onCheckedChange = onSetIncludePreReleases,
            switchTestTag = "settings_github_prerelease_switch"
        )

        SettingsFlatSwitchRow(
            rowId = "github_autocheck",
            title = stringResource(R.string.settings_github_autocheck_title),
            subtitle = stringResource(R.string.settings_github_autocheck_desc),
            checked = settings.autoCheckUpdates,
            onCheckedChange = onSetAutoCheckUpdates,
            switchTestTag = "settings_github_autocheck_switch"
        )

        // Compact release banner shown once an update is discovered
        AnimatedVisibility(visible = availableRelease != null) {
            availableRelease?.let { release ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateCard,
                    border = BorderStroke(
                        1.dp,
                        if (readyState != null) CloudEmerald.copy(alpha = 0.65f) else HardcoreGold.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_github_release_summary")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NewReleases,
                                contentDescription = null,
                                tint = if (readyState != null) CloudEmerald else HardcoreGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = release.name.ifBlank { "KoreDS ${release.tagName}" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (release.isPreRelease) {
                                SettingsStatusBadge(
                                    text = stringResource(R.string.update_prerelease_badge),
                                    accent = HardcoreGold
                                )
                            }
                        }
                        val sizePart = if (release.apkAssetSizeBytes > 0L) {
                            " • ${KoreFormatters.formatBytes(release.apkAssetSizeBytes)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} → ${release.tagName}$sizePart",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (readyState != null) CloudEmerald else SettingsAccent
                        )
                    }
                }
            }
        }

        val combinedError = installError ?: downloadError ?: (updateCheckState as? UpdateCheckState.Error)?.message
        if (!combinedError.isNullOrBlank()) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = combinedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = AlertCrimson
                )
                if (hasSignatureMismatch && availableRelease != null && readyState != null) {
                    SettingsActionButton(
                        label = "Try Installing Anyway",
                        style = SettingsActionButtonStyle.SECONDARY,
                        accentColor = HardcoreGold,
                        onClick = {
                            launchSystemApkInstaller(
                                release = availableRelease,
                                apkPath = readyState.apkFilePath,
                                bypassSignatureWarning = true
                            )
                        }
                    )
                }
            }
        }

        SideEffect {
            if (downloadingState != null) {
                navigator?.registerAction("github_check_actions", 0, onCancelDownload)
            } else {
                if (!isChecking) {
                    navigator?.registerAction("github_check_actions", 0, onScanForUpdates)
                }
                if (hasUpdateAvailable) {
                    navigator?.registerAction("github_check_actions", 1, primaryUpdateAction)
                }
            }
        }
        SettingsRowContainer(rowId = "github_check_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    label = if (isChecking) {
                        stringResource(R.string.settings_updates_scanning_button)
                    } else {
                        stringResource(R.string.settings_updates_scan_button)
                    },
                    icon = if (isChecking) null else Icons.Default.Refresh,
                    style = SettingsActionButtonStyle.SECONDARY,
                    enabled = !isChecking && downloadingState == null,
                    isSubFocused = isFocused && downloadingState == null && subIdx == 0,
                    onClick = {
                        navigator?.focusRowById("github_check_actions")
                        onScanForUpdates()
                    },
                    modifier = Modifier.testTag("settings_github_check_button")
                )

                AnimatedVisibility(
                    visible = availableRelease != null,
                    enter = fadeIn(tween(200)) + expandHorizontally(spring(stiffness = Spring.StiffnessMediumLow)),
                    exit = fadeOut(tween(150)) + shrinkHorizontally()
                ) {
                    availableRelease?.let { release ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MorphingUpdateActionButton(
                                release = release,
                                downloadingState = downloadingState,
                                readyState = readyState,
                                onClick = {
                                    navigator?.focusRowById("github_check_actions")
                                    primaryUpdateAction()
                                },
                                modifier = Modifier
                                    .settingsSubActionHighlight(isFocused && downloadingState == null && subIdx == 1)
                            )

                            if (downloadingState != null) {
                                IconButton(
                                    onClick = {
                                        navigator?.focusRowById("github_check_actions")
                                        onCancelDownload()
                                    },
                                    modifier = Modifier
                                        .settingsSubActionHighlight(isFocused && subIdx == 0)
                                        .testTag("settings_github_cancel_download_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.settings_updates_cancel_download_cd),
                                        tint = AlertCrimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_updates"
        )
    }
}

/**
 * Single morphing action button that starts as "Download", fills horizontally like a live
 * progress bar during APK streaming, and morphs cleanly into "Install" once finished.
 */
@Composable
internal fun MorphingUpdateActionButton(
    release: GitHubReleaseInfo,
    downloadingState: ApkUpdateDownloadState.Downloading?,
    readyState: ApkUpdateDownloadState.ReadyToInstall?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = when {
        readyState != null -> MorphUpdatePhase.INSTALL
        downloadingState != null -> MorphUpdatePhase.DOWNLOADING
        else -> MorphUpdatePhase.DOWNLOAD
    }
    val hasDeterminateTotal = (downloadingState?.totalBytes ?: 0L) > 0L
    val animatedFill by animateFloatAsState(
        targetValue = when (phase) {
            MorphUpdatePhase.DOWNLOAD -> 0f
            MorphUpdatePhase.DOWNLOADING -> if (hasDeterminateTotal) {
                downloadingState?.progressFraction ?: 0f
            } else {
                0f
            }
            MorphUpdatePhase.INSTALL -> 1f
        },
        animationSpec = tween(durationMillis = 180, easing = LinearEasing),
        label = "update_button_fill_progress"
    )

    val shape = RoundedCornerShape(10.dp)
    val baseContainerColor = when (phase) {
        MorphUpdatePhase.DOWNLOAD -> SettingsAccent
        MorphUpdatePhase.DOWNLOADING -> SlateElevated
        MorphUpdatePhase.INSTALL -> CloudEmerald
    }
    val borderColor = when (phase) {
        MorphUpdatePhase.DOWNLOAD -> SettingsAccent
        MorphUpdatePhase.DOWNLOADING -> SettingsAccent.copy(alpha = 0.85f)
        MorphUpdatePhase.INSTALL -> CloudEmerald
    }

    Surface(
        shape = shape,
        color = baseContainerColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
            .height(42.dp)
            .widthIn(min = 160.dp)
            .clip(shape)
            .clickable(
                enabled = phase != MorphUpdatePhase.DOWNLOADING,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("settings_github_morph_action_button")
    ) {
        Box(
            modifier = Modifier.fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            // Live left-to-right progress bar fill inside the Download button
            if (phase == MorphUpdatePhase.DOWNLOADING) {
                val fillFraction = if (hasDeterminateTotal) {
                    animatedFill
                } else {
                    val infiniteTransition = rememberInfiniteTransition(label = "indeterminate_update_fill")
                    val indeterminateSweep by infiniteTransition.animateFloat(
                        initialValue = 0.18f,
                        targetValue = 0.88f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 900, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "indeterminate_sweep_fraction"
                    )
                    indeterminateSweep
                }
                Box(modifier = Modifier.matchParentSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        SettingsAccent.copy(alpha = 0.90f),
                                        CloudEmerald.copy(alpha = 0.92f)
                                    )
                                )
                            )
                            .testTag("settings_github_download_progress_fill")
                    )
                }
            }

            AnimatedContent(
                targetState = phase,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "morph_update_button_content"
            ) { currentPhase ->
                when (currentPhase) {
                    MorphUpdatePhase.DOWNLOAD -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = ObsidianDeck,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_updates_download_button),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianDeck,
                                maxLines = 1
                            )
                        }
                    }

                    MorphUpdatePhase.DOWNLOADING -> {
                        val pctText = if (hasDeterminateTotal && downloadingState != null) {
                            val pct = (downloadingState.progressFraction * 100f).roundToInt().coerceIn(0, 100)
                            "$pct% • ${KoreFormatters.formatBytes(downloadingState.downloadedBytes)} / ${KoreFormatters.formatBytes(downloadingState.totalBytes)}"
                        } else if (downloadingState != null && downloadingState.downloadedBytes > 0L) {
                            "Downloading ${KoreFormatters.formatBytes(downloadingState.downloadedBytes)}…"
                        } else {
                            "Downloading…"
                        }
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = pctText,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    MorphUpdatePhase.INSTALL -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.InstallMobile,
                                contentDescription = null,
                                tint = ObsidianDeck,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.settings_updates_install_button),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = ObsidianDeck,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AboutKoreDsSettingsCard(
    settings: UserSettings,
    isDualScreenModeActive: Boolean,
    onRerunSetupWizard: () -> Unit = {},
    onClearAllCredentials: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null
) {
    val navigator = LocalSettingsNavigator.current

    SettingsCard(
        title = "About KoreDS & Service Sessions",
        subtitle = "KoreDS v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Controller-First Dual-Screen Handheld Launcher",
        icon = {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        SideEffect {
            navigator?.registerAction("rerun_setup_wizard", 0, onRerunSetupWizard)
        }
        SettingsRowContainer(rowId = "rerun_setup_wizard") { isFocused, _, _ ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "First-Time Setup Wizard",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary
                    )
                    Text(
                        text = "Revisit the 8-step welcome wizard with all your current settings kept intact.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                SettingsActionButton(
                    label = "Re-run Setup Wizard",
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused,
                    onClick = {
                        navigator?.focusRowById("rerun_setup_wizard")
                        onRerunSetupWizard()
                    },
                    modifier = Modifier.testTag("rerun_setup_wizard_button")
                )
            }
        }

        SettingsDivider()

        Text(
            text = "RomM Cloud and RetroAchievements sign-ins live directly on their own pages with controller-cursor and 2nd-screen touch support. Optional pages can be hidden anytime in Home Hub.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ServiceStatusPill(
                icon = {
                    Icon(
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = if (settings.isRommConfigured) CloudEmerald else TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = "RomM Cloud",
                status = when {
                    settings.isRommConfigured && !settings.showCloudPage -> "Signed In (Hidden)"
                    settings.isRommConfigured -> "Signed In"
                    !settings.showCloudPage -> "Page Hidden"
                    else -> "Sign in on Cloud tab"
                },
                active = settings.isRommConfigured,
                modifier = Modifier.weight(1f)
            )
            ServiceStatusPill(
                icon = {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = if (settings.isRaConfigured) HardcoreGold else TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = "RetroAchievements",
                status = when {
                    settings.isRaConfigured && !settings.showTrophiesPage -> "Paused (Hidden)"
                    settings.isRaConfigured -> "Signed In (${settings.raUsername})"
                    !settings.showTrophiesPage -> "Page Hidden"
                    else -> "Sign in on Trophies tab"
                },
                active = settings.isRaConfigured,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Active Display Posture: " + if (isDualScreenModeActive) "Dual-Screen Companion Deck Active" else "Single-Screen Deck",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        SettingsDivider()

        SideEffect {
            navigator?.registerAction("clear_credentials", 0, onClearAllCredentials)
        }
        SettingsRowContainer(rowId = "clear_credentials") { isFocused, _, _ ->
            SettingsActionButton(
                label = stringResource(R.string.settings_clear_credentials),
                icon = Icons.Default.DeleteOutline,
                style = SettingsActionButtonStyle.DANGER,
                isSubFocused = isFocused,
                onClick = {
                    navigator?.focusRowById("clear_credentials")
                    onClearAllCredentials()
                },
                modifier = Modifier.testTag("clear_credentials_button")
            )
        }

        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_about"
        )
    }
}

@Composable
private fun ServiceStatusPill(
    icon: @Composable () -> Unit,
    label: String,
    status: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateCard,
        border = BorderStroke(
            1.dp,
            if (active) CloudEmerald.copy(alpha = 0.45f) else HairlineBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                icon()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) CloudEmerald else TextPrimary
            )
        }
    }
}
