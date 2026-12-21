package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.StayPrimaryPortrait
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FaceButtonLayout
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.remote.ScrapeProgress
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    hasAllFilesAccess: Boolean,
    hardwareSecondaryConnected: Boolean,
    scrapeProgress: ScrapeProgress,
    onToggleSplitSimulator: () -> Unit,
    onSetButtonLayout: (FaceButtonLayout) -> Unit,
    onSetFocusHaptics: (Boolean) -> Unit,
    onSaveRootPathAndScan: (String) -> Unit,
    onGenerateSlugFolders: (String) -> Unit,
    onScrapeMissing: () -> Unit,
    onRescrapeAll: () -> Unit,
    onConnectRomm: (String, RommAuthMode, String, String, String) -> Unit,
    onSaveRaAccount: (String, String) -> Unit,
    onClearCredentials: () -> Unit,
    onRefreshStoragePermission: () -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onNavigateHome() }

    val context = LocalContext.current

    var rootPathInput by remember(settings.rootRomsPath) { mutableStateOf(settings.rootRomsPath) }
    var rommUrlInput by remember(settings.rommBaseUrl) { mutableStateOf(settings.rommBaseUrl) }
    var rommAuthMode by remember(settings.rommAuthMode) { mutableStateOf(settings.rommAuthMode) }
    var rommUsernameInput by remember(settings.rommUsername) { mutableStateOf(settings.rommUsername) }
    var rommPasswordInput by remember { mutableStateOf("") }
    var rommApiTokenInput by remember(settings.rommApiToken) {
        mutableStateOf(settings.rommApiToken.removePrefix("Bearer ").trim())
    }

    var raUsernameInput by remember(settings.raUsername) { mutableStateOf(settings.raUsername) }
    var raApiKeyInput by remember(settings.raApiKey) { mutableStateOf(settings.raApiKey) }

    LaunchedEffect(settings.rootRomsPath) {
        rootPathInput = settings.rootRomsPath
    }

    val allFilesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshStoragePermission()
    }

    val folderTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val resolved = resolveDirectoryPathFromTreeUri(treeUri)
            if (resolved != null) {
                rootPathInput = resolved
                onSaveRootPathAndScan(resolved)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("settings_list"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. AYN Thor Dual-Screen & Controller UX
        item {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AYN Thor Secondary Display", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (hardwareSecondaryConnected) "CONNECTED (PRESENTATION)" else "NOT DETECTED",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hardwareSecondaryConnected) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant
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
                            text = stringResource(R.string.settings_split_sim_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.settings_split_sim_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = settings.splitDualScreenSimulator,
                        onCheckedChange = { onToggleSplitSimulator() },
                        modifier = Modifier.testTag("settings_split_sim_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text(
                    text = stringResource(R.string.settings_button_layout_title),
                    style = MaterialTheme.typography.titleMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            text = stringResource(R.string.settings_haptics_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.focusHapticsEnabled,
                        onCheckedChange = onSetFocusHaptics,
                        modifier = Modifier.testTag("settings_haptics_switch")
                    )
                }
            }
        }

        // 2. Local Library & Storage
        item {
            SettingsCard(
                title = stringResource(R.string.settings_section_storage),
                icon = {
                    Icon(
                        Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (hasAllFilesAccess) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (hasAllFilesAccess) "All-Files Storage Access Granted" else "All-Files Access Not Granted",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    if (!hasAllFilesAccess && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        FilledTonalButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { allFilesLauncher.launch(intent) }
                                    .onFailure {
                                        allFilesLauncher.launch(
                                            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                        )
                                    }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Grant")
                        }
                    }
                }

                OutlinedTextField(
                    value = rootPathInput,
                    onValueChange = { rootPathInput = it },
                    label = { Text(stringResource(R.string.settings_root_path_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_root_path_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveRootPathAndScan(rootPathInput) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_save_scan_button")
                    ) {
                        Text(stringResource(R.string.settings_save_and_scan))
                    }
                    OutlinedButton(
                        onClick = { folderTreeLauncher.launch(null) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Browse Folder")
                    }
                    FilledTonalButton(
                        onClick = { onGenerateSlugFolders(rootPathInput) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.local_create_folder_structure))
                    }
                }
            }
        }

        // 3. Libretro Artwork Scraper
        item {
            SettingsCard(
                title = stringResource(R.string.settings_section_scraper),
                icon = {
                    Icon(
                        Icons.Default.ImageSearch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Text(
                    text = "Source: thumbnails.libretro.com (Named_Boxarts primary • Named_Titles fallback • Fuzzy No-Intro matching)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (scrapeProgress.isScraping && scrapeProgress.total > 0) {
                    Text(
                        text = "Scraping ${scrapeProgress.currentTitle} (${scrapeProgress.completed}/${scrapeProgress.total} • ${scrapeProgress.hits} matched)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onScrapeMissing,
                        enabled = !scrapeProgress.isScraping,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_scrape_missing_button")
                    ) {
                        Text(stringResource(R.string.settings_scrape_missing))
                    }
                    OutlinedButton(
                        onClick = onRescrapeAll,
                        enabled = !scrapeProgress.isScraping,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.settings_rescrape_all))
                    }
                }
            }
        }

        // 4. RomM Cloud Server Account
        item {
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
                OutlinedTextField(
                    value = rommUrlInput,
                    onValueChange = { rommUrlInput = it },
                    label = { Text(stringResource(R.string.settings_romm_url)) },
                    placeholder = { Text("http://192.168.1.50:3000 or https://romm.domain.tld") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_romm_url_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = rommAuthMode == RommAuthMode.OAUTH,
                        onClick = { rommAuthMode = RommAuthMode.OAUTH },
                        label = { Text(stringResource(R.string.settings_romm_auth_oauth)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = rommAuthMode == RommAuthMode.API_TOKEN,
                        onClick = { rommAuthMode = RommAuthMode.API_TOKEN },
                        label = { Text(stringResource(R.string.settings_romm_auth_token)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }

                if (rommAuthMode == RommAuthMode.OAUTH) {
                    OutlinedTextField(
                        value = rommUsernameInput,
                        onValueChange = { rommUsernameInput = it },
                        label = { Text(stringResource(R.string.settings_romm_username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rommPasswordInput,
                        onValueChange = { rommPasswordInput = it },
                        label = { Text(stringResource(R.string.settings_romm_password)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = rommApiTokenInput,
                        onValueChange = { rommApiTokenInput = it },
                        label = { Text(stringResource(R.string.settings_romm_token)) },
                        placeholder = { Text("rmm_...") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        onConnectRomm(
                            rommUrlInput,
                            rommAuthMode,
                            rommUsernameInput,
                            rommPasswordInput,
                            rommApiTokenInput
                        )
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_romm_connect_button")
                ) {
                    Text(stringResource(R.string.settings_romm_connect))
                }
            }
        }

        // 5. RetroAchievements Account & One-Tap Credential Wipe
        item {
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
                OutlinedTextField(
                    value = raUsernameInput,
                    onValueChange = { raUsernameInput = it },
                    label = { Text(stringResource(R.string.settings_ra_username)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_ra_username_input")
                )
                OutlinedTextField(
                    value = raApiKeyInput,
                    onValueChange = { raApiKeyInput = it },
                    label = { Text(stringResource(R.string.settings_ra_api_key)) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_ra_key_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSaveRaAccount(raUsernameInput, raApiKeyInput) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("settings_ra_save_button")
                    ) {
                        Text(stringResource(R.string.settings_ra_connect))
                    }

                    TextButton(
                        onClick = {
                            val browserIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://retroachievements.org/settings")
                            )
                            runCatching { context.startActivity(browserIntent) }
                        },
                        modifier = Modifier.height(48.dp)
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

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                OutlinedButton(
                    onClick = {
                        rommPasswordInput = ""
                        rommApiTokenInput = ""
                        raApiKeyInput = ""
                        onClearCredentials()
                    },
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
}

@Composable
private fun SettingsCard(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                icon()
                Text(text = title, style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

private fun resolveDirectoryPathFromTreeUri(treeUri: Uri): String? {
    val seg = treeUri.lastPathSegment ?: return null
    return when {
        seg.startsWith("primary:") -> "/storage/emulated/0/${seg.removePrefix("primary:")}"
        seg.contains(":") -> {
            val parts = seg.split(":", limit = 2)
            "/storage/${parts[0]}/${parts[1]}"
        }
        else -> null
    }
}
