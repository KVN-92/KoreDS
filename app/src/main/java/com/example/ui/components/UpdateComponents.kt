package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.remote.ApkInstallPreflight
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.GitHubReleaseInfo
import com.example.data.remote.GitHubUpdateClient
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import java.io.File

@Composable
fun GitHubUpdateBanner(
    release: GitHubReleaseInfo,
    apkDownloadState: ApkUpdateDownloadState,
    onViewUpdate: () -> Unit,
    onDismissForBuild: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 16.dp
) {
    val isDownloading = apkDownloadState is ApkUpdateDownloadState.Downloading
    val isReady = apkDownloadState is ApkUpdateDownloadState.ReadyToInstall &&
        apkDownloadState.tagName == release.tagName

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 5.dp)
            .testTag("github_update_banner"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, CloudEmerald.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.NewReleases,
                contentDescription = null,
                tint = if (release.isPreRelease) HardcoreGold else CloudEmerald,
                modifier = Modifier.size(22.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when {
                            isDownloading -> "Downloading KoreDS ${release.tagName}…"
                            isReady -> "Update Ready to Install"
                            else -> stringResource(R.string.update_banner_title)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (release.isPreRelease) {
                        Surface(
                            color = HardcoreGoldContainer,
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(1.dp, HardcoreGold)
                        ) {
                            Text(
                                text = stringResource(R.string.update_prerelease_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = HardcoreGold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (apkDownloadState is ApkUpdateDownloadState.Downloading) {
                        "${formatBytes(apkDownloadState.downloadedBytes)} / ${formatBytes(apkDownloadState.totalBytes)}"
                    } else {
                        "v${BuildConfig.VERSION_NAME} → ${release.tagName}" +
                            if (release.apkAssetSizeBytes > 0L) " • ${formatBytes(release.apkAssetSizeBytes)}" else ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isDownloading) {
                TextButton(
                    onClick = onDismissForBuild,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Skip", maxLines = 1)
                }
            }

            Button(
                onClick = onViewUpdate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloudEmerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("github_update_view_button")
            ) {
                Text(
                    text = if (isReady) "Install" else stringResource(R.string.update_view_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GitHubUpdateDialog(
    release: GitHubReleaseInfo,
    apkDownloadState: ApkUpdateDownloadState,
    maxContentHeight: Dp = 320.dp,
    isSafeUrl: (String) -> Boolean,
    onStartDownload: (GitHubReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onSkipThisBuild: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var canInstallApps by remember { mutableStateOf(GitHubUpdateClient.canInstallPackages(context)) }
    var installError by remember { mutableStateOf<String?>(null) }
    var hasSignatureMismatch by remember { mutableStateOf(false) }
    var autoLaunchedForPath by remember { mutableStateOf<String?>(null) }

    fun launchSystemApkInstaller(apkPath: String, bypassSignatureWarning: Boolean = false) {
        val file = File(apkPath)
        if (!file.exists()) {
            installError = "Downloaded APK file is missing. Tap Download & Install to retry."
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
                if (!bypassSignatureWarning) {
                    return
                }
            }
            is ApkInstallPreflight.Compatible -> {
                hasSignatureMismatch = false
                installError = null
            }
        }
        canInstallApps = GitHubUpdateClient.canInstallPackages(context)
        if (!canInstallApps) {
            return
        }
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
        canInstallApps = GitHubUpdateClient.canInstallPackages(context)
        val ready = apkDownloadState as? ApkUpdateDownloadState.ReadyToInstall
        if (canInstallApps && ready != null && ready.tagName == release.tagName) {
            launchSystemApkInstaller(ready.apkFilePath)
        }
    }

    // Auto-launch the Android package installer right after download completes when permission is already granted
    LaunchedEffect(apkDownloadState) {
        val ready = apkDownloadState as? ApkUpdateDownloadState.ReadyToInstall
        if (ready != null && ready.tagName == release.tagName && autoLaunchedForPath != ready.apkFilePath) {
            autoLaunchedForPath = ready.apkFilePath
            canInstallApps = GitHubUpdateClient.canInstallPackages(context)
            if (canInstallApps) {
                launchSystemApkInstaller(ready.apkFilePath)
            } else {
                // Still run preflight early so any key mismatch or corruption is visible right away
                val preflight = GitHubUpdateClient.inspectDownloadedApk(context, File(ready.apkFilePath))
                if (preflight is ApkInstallPreflight.SignatureMismatch) {
                    hasSignatureMismatch = true
                    installError = preflight.message
                } else if (preflight is ApkInstallPreflight.InvalidOrIncompatible) {
                    hasSignatureMismatch = false
                    installError = preflight.message
                }
            }
        }
    }

    fun openSafeUrl(url: String) {
        if (!isSafeUrl(url)) return
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val readyState = (apkDownloadState as? ApkUpdateDownloadState.ReadyToInstall)
        ?.takeIf { it.tagName == release.tagName }
    val downloadingState = (apkDownloadState as? ApkUpdateDownloadState.Downloading)
        ?.takeIf { it.tagName == release.tagName }

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NewReleases,
                        contentDescription = null,
                        tint = if (release.isPreRelease) HardcoreGold else CloudEmerald
                    )
                    Text(
                        text = stringResource(R.string.update_dialog_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Installed v${BuildConfig.VERSION_NAME} → ${release.tagName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = if (release.isPreRelease) HardcoreGoldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(
                            1.dp,
                            if (release.isPreRelease) HardcoreGold else CloudEmerald
                        )
                    ) {
                        Text(
                            text = if (release.isPreRelease) {
                                stringResource(R.string.update_prerelease_badge)
                            } else {
                                stringResource(R.string.update_stable_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (release.isPreRelease) HardcoreGold else CloudEmerald,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxContentHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!release.apkAssetName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "SIDELOAD APK PACKAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudEmerald
                            )
                            Text(
                                text = "${release.apkAssetName} (${formatBytes(release.apkAssetSizeBytes)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            when {
                                downloadingState != null -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Downloading in app…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (downloadingState.totalBytes > 0L) {
                                                "${(downloadingState.progressFraction * 100).toInt()}% • ${formatBytes(downloadingState.downloadedBytes)}"
                                            } else {
                                                formatBytes(downloadingState.downloadedBytes)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CloudEmerald
                                        )
                                    }
                                    if (downloadingState.totalBytes > 0L) {
                                        LinearProgressIndicator(
                                            progress = { downloadingState.progressFraction },
                                            color = CloudEmerald,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            color = CloudEmerald,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                readyState != null -> {
                                    Text(
                                        text = if (canInstallApps) {
                                            "APK downloaded and ready. Tap Install Update Now to apply it."
                                        } else {
                                            "APK downloaded! Enable \"Install unknown apps\" for KoreDS once, then tap Install Update Now."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (canInstallApps) CloudEmerald else HardcoreGold
                                    )
                                }

                                apkDownloadState is ApkUpdateDownloadState.Error -> {
                                    Text(
                                        text = apkDownloadState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            installError?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = "WHAT CHANGED IN THIS UPDATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = release.changelogSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { openSafeUrl(release.htmlUrl) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.update_open_github))
                }

                when {
                    downloadingState != null -> {
                        OutlinedButton(
                            onClick = onCancelDownload,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("github_cancel_download_button")
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.update_cancel_download))
                        }
                    }

                    readyState != null && !canInstallApps -> {
                        Button(
                            onClick = {
                                val permIntent = GitHubUpdateClient.createUnknownSourcesSettingsIntent(context)
                                runCatching { unknownSourcesLauncher.launch(permIntent) }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HardcoreGold,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("github_allow_installs_button")
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.update_allow_unknown_sources))
                        }
                    }

                    readyState != null -> {
                        if (hasSignatureMismatch) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(GitHubUpdateClient.createAppDetailsSettingsIntent(context))
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("github_open_app_info_button")
                            ) {
                                Text("App Info (Uninstall Old Key)")
                            }
                        }
                        Button(
                            onClick = {
                                launchSystemApkInstaller(
                                    apkPath = readyState.apkFilePath,
                                    bypassSignatureWarning = hasSignatureMismatch
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CloudEmerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("github_install_apk_button")
                        ) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.update_install_now))
                        }
                    }

                    release.hasDownloadableApk -> {
                        Button(
                            onClick = { onStartDownload(release) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CloudEmerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("github_download_apk_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.update_download_apk))
                        }
                    }

                    else -> {
                        Button(
                            onClick = {
                                openSafeUrl(release.preferredBrowserUrl())
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CloudEmerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("github_download_apk_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.update_open_github))
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSkipThisBuild,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.update_dismiss_version))
            }
        }
    )
}
