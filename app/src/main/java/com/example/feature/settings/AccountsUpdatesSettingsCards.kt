package com.example.feature.settings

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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.remote.UpdateCheckState
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold

@Composable
internal fun RommAccountSettingsCard(
    urlInput: String,
    authMode: RommAuthMode,
    usernameInput: String,
    passwordInput: String,
    apiTokenInput: String,
    onUrlChange: (String) -> Unit,
    onAuthModeChange: (RommAuthMode) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onApiTokenChange: (String) -> Unit,
    onConnect: () -> Unit,
    onSetTextEditing: (Boolean) -> Unit = {}
) {
    val navigator = LocalSettingsNavigator.current

    SettingsCard(
        title = stringResource(R.string.settings_section_romm),
        icon = {
            Icon(
                Icons.Default.Cloud,
                contentDescription = null,
                tint = CloudEmerald
            )
        }
    ) {
        SettingsRowContainer(
            rowId = "romm_url_input",
            onSetTextEditing = onSetTextEditing
        ) { _, _, focusRequester ->
            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                label = { Text(stringResource(R.string.settings_romm_url)) },
                placeholder = { Text("http://192.168.1.50:3000 or https://romm.domain.tld") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsNavigableTextField(
                        rowId = "romm_url_input",
                        navigator = navigator,
                        focusRequester = focusRequester,
                        onSetTextEditing = onSetTextEditing
                    )
                    .testTag("settings_romm_url_input")
            )
        }

        SettingsRowContainer(rowId = "romm_auth_mode") { _, _, _ ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = authMode == RommAuthMode.OAUTH,
                    onClick = { onAuthModeChange(RommAuthMode.OAUTH) },
                    label = { Text(stringResource(R.string.settings_romm_auth_oauth)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = authMode == RommAuthMode.API_TOKEN,
                    onClick = { onAuthModeChange(RommAuthMode.API_TOKEN) },
                    label = { Text(stringResource(R.string.settings_romm_auth_token)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        if (authMode == RommAuthMode.OAUTH) {
            SettingsRowContainer(
                rowId = "romm_username_input",
                onSetTextEditing = onSetTextEditing
            ) { _, _, focusRequester ->
                OutlinedTextField(
                    value = usernameInput,
                    onValueChange = onUsernameChange,
                    label = { Text(stringResource(R.string.settings_romm_username)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsNavigableTextField(
                            rowId = "romm_username_input",
                            navigator = navigator,
                            focusRequester = focusRequester,
                            onSetTextEditing = onSetTextEditing
                        )
                )
            }
            SettingsRowContainer(
                rowId = "romm_password_input",
                onSetTextEditing = onSetTextEditing
            ) { _, _, focusRequester ->
                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = onPasswordChange,
                    label = { Text(stringResource(R.string.settings_romm_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsNavigableTextField(
                            rowId = "romm_password_input",
                            navigator = navigator,
                            focusRequester = focusRequester,
                            onSetTextEditing = onSetTextEditing
                        )
                )
            }
        } else {
            SettingsRowContainer(
                rowId = "romm_token_input",
                onSetTextEditing = onSetTextEditing
            ) { _, _, focusRequester ->
                OutlinedTextField(
                    value = apiTokenInput,
                    onValueChange = onApiTokenChange,
                    label = { Text(stringResource(R.string.settings_romm_token)) },
                    placeholder = { Text("rmm_...") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsNavigableTextField(
                            rowId = "romm_token_input",
                            navigator = navigator,
                            focusRequester = focusRequester,
                            onSetTextEditing = onSetTextEditing
                        )
                )
            }
        }

        SideEffect {
            navigator?.registerAction("romm_connect", 0, onConnect)
        }
        SettingsRowContainer(rowId = "romm_connect") { _, _, _ ->
            Button(
                onClick = onConnect,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_romm_connect_button")
            ) {
                Text(stringResource(R.string.settings_romm_connect))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RetroAchievementsSettingsCard(
    usernameInput: String,
    apiKeyInput: String,
    onUsernameChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onSaveAccount: () -> Unit,
    onOpenRaSettingsUrl: () -> Unit,
    onClearAllCredentials: () -> Unit,
    onSetTextEditing: (Boolean) -> Unit = {}
) {
    val navigator = LocalSettingsNavigator.current

    SettingsCard(
        title = stringResource(R.string.settings_section_ra),
        icon = {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = HardcoreGold
            )
        }
    ) {
        SettingsRowContainer(
            rowId = "ra_username_input",
            onSetTextEditing = onSetTextEditing
        ) { _, _, focusRequester ->
            OutlinedTextField(
                value = usernameInput,
                onValueChange = onUsernameChange,
                label = { Text(stringResource(R.string.settings_ra_username)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsNavigableTextField(
                        rowId = "ra_username_input",
                        navigator = navigator,
                        focusRequester = focusRequester,
                        onSetTextEditing = onSetTextEditing
                    )
                    .testTag("settings_ra_username_input")
            )
        }
        SettingsRowContainer(
            rowId = "ra_api_key_input",
            onSetTextEditing = onSetTextEditing
        ) { _, _, focusRequester ->
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = onApiKeyChange,
                label = { Text(stringResource(R.string.settings_ra_api_key)) },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsNavigableTextField(
                        rowId = "ra_api_key_input",
                        navigator = navigator,
                        focusRequester = focusRequester,
                        onSetTextEditing = onSetTextEditing
                    )
                    .testTag("settings_ra_key_input")
            )
        }

        SideEffect {
            navigator?.registerAction("ra_actions", 0, onSaveAccount)
            navigator?.registerAction("ra_actions", 1, onOpenRaSettingsUrl)
        }
        SettingsRowContainer(rowId = "ra_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveAccount,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 0)
                        .testTag("settings_ra_save_button")
                ) {
                    Text(stringResource(R.string.settings_ra_connect))
                }

                TextButton(
                    onClick = onOpenRaSettingsUrl,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 1)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_ra_helper_link))
                }
            }
        }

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
    }
}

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
    onSetTextEditing: (Boolean) -> Unit = {}
) {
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
                text = "Installed Build: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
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
    }
}
