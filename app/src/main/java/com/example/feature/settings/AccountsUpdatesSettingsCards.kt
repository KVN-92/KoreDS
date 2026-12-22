package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.di.InlineCardFeedback
import com.example.data.local.UserSettings
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.UpdateCheckState
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GitHubUpdatesSettingsCard(
    settings: UserSettings,
    updateCheckState: UpdateCheckState,
    githubRepoInput: String,
    githubTokenInput: String,
    onRepoChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onSetIncludePreReleases: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onSaveAndCheck: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null,
    onSetTextEditing: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val installedKeyId = remember(context) {
        GitHubUpdateClient.getInstalledSigningKeyShortId(context)
    }
    val navigator = LocalSettingsNavigator.current
    val isChecking = updateCheckState is UpdateCheckState.Checking
    val hasUpdateAvailable = updateCheckState is UpdateCheckState.UpdateAvailable

    SettingsCard(
        title = stringResource(R.string.settings_section_updates),
        icon = {
            Icon(
                Icons.Default.SystemUpdateAlt,
                contentDescription = null,
                tint = CloudEmerald
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildString {
                    append("Installed Build: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    if (installedKeyId.isNotBlank()) {
                        append(" • Key $installedKeyId")
                    }
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            when (updateCheckState) {
                is UpdateCheckState.Checking -> {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                is UpdateCheckState.UpToDate -> {
                    Text(
                        text = "UP TO DATE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CloudEmerald
                    )
                }
                is UpdateCheckState.UpdateAvailable -> {
                    Text(
                        text = "UPDATE: ${updateCheckState.release.tagName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HardcoreGold
                    )
                }
                else -> Unit
            }
        }

        SettingsRowContainer(
            rowId = "github_repo_input",
            onSetTextEditing = onSetTextEditing
        ) { _, _, focusRequester ->
            OutlinedTextField(
                value = githubRepoInput,
                onValueChange = onRepoChange,
                label = { Text(stringResource(R.string.settings_github_repo_label)) },
                placeholder = { Text("username/KoreDS") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsNavigableTextField(
                        rowId = "github_repo_input",
                        navigator = navigator,
                        focusRequester = focusRequester,
                        onSetTextEditing = onSetTextEditing
                    )
                    .testTag("settings_github_repo_input")
            )
        }

        SettingsRowContainer(
            rowId = "github_token_input",
            onSetTextEditing = onSetTextEditing
        ) { _, _, focusRequester ->
            OutlinedTextField(
                value = githubTokenInput,
                onValueChange = onTokenChange,
                label = { Text(stringResource(R.string.settings_github_token_label)) },
                placeholder = { Text("ghp_... or github_pat_...") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsNavigableTextField(
                        rowId = "github_token_input",
                        navigator = navigator,
                        focusRequester = focusRequester,
                        onSetTextEditing = onSetTextEditing
                    )
                    .testTag("settings_github_token_input")
            )
        }

        SettingsRowContainer(rowId = "github_prereleases") { _, _, _ ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_github_prerelease_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.settings_github_prerelease_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.includePreReleases,
                    onCheckedChange = onSetIncludePreReleases,
                    modifier = Modifier.testTag("settings_github_prerelease_switch")
                )
            }
        }

        SettingsRowContainer(rowId = "github_autocheck") { _, _, _ ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_github_autocheck_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.settings_github_autocheck_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = onSetAutoCheckUpdates,
                    modifier = Modifier.testTag("settings_github_autocheck_switch")
                )
            }
        }

        if (updateCheckState is UpdateCheckState.Error) {
            Text(
                text = updateCheckState.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        SideEffect {
            if (!isChecking) {
                navigator?.registerAction("github_check_actions", 0, onSaveAndCheck)
            }
            if (hasUpdateAvailable) {
                navigator?.registerAction("github_check_actions", 1, onOpenUpdateDialog)
            }
        }
        SettingsRowContainer(rowId = "github_check_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveAndCheck,
                    enabled = !isChecking,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 0 && hasUpdateAvailable)
                        .testTag("settings_github_check_button")
                ) {
                    Text(stringResource(R.string.settings_github_check_now))
                }

                if (updateCheckState is UpdateCheckState.UpdateAvailable) {
                    FilledTonalButton(
                        onClick = onOpenUpdateDialog,
                        modifier = Modifier
                            .height(48.dp)
                            .settingsSubActionHighlight(isFocused && subIdx == 1)
                            .testTag("settings_github_open_release_button")
                    ) {
                        Icon(Icons.Default.NewReleases, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${stringResource(R.string.update_view_button)} (${updateCheckState.release.tagName})")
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

@Composable
internal fun AboutKoreDsSettingsCard(
    settings: UserSettings,
    isDualScreenModeActive: Boolean,
    onClearAllCredentials: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null
) {
    val navigator = LocalSettingsNavigator.current

    SettingsCard(
        title = "About KoreDS & Service Sessions",
        icon = {
            Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        Text(
            text = "KoreDS v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Controller-First Dual-Screen Handheld Launcher",
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            text = "RomM Cloud and RetroAchievements sign-ins live directly on their own pages with controller-cursor and 2nd-screen touch support. Optional pages can be hidden anytime in General.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ServiceStatusPill(
                icon = {
                    Icon(
                        imageVector = Icons.Default.Cloud,
                        contentDescription = null,
                        tint = if (settings.isRommConfigured) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        tint = if (settings.isRaConfigured) HardcoreGold else MaterialTheme.colorScheme.onSurfaceVariant,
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        SideEffect {
            navigator?.registerAction("clear_credentials", 0, onClearAllCredentials)
        }
        SettingsRowContainer(rowId = "clear_credentials") { _, _, _ ->
            OutlinedButton(
                onClick = onClearAllCredentials,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("clear_credentials_button")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_clear_credentials))
            }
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
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (active) CloudEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = status,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) CloudEmerald else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
