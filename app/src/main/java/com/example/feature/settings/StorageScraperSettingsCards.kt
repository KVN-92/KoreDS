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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.di.InlineCardFeedback
import com.example.core.storage.KoreWorkspaceManager
import com.example.core.storage.StorageMaintenanceSnapshot
import com.example.core.storage.WorkspaceStatusSnapshot
import com.example.core.util.KoreFormatters
import com.example.data.remote.ScrapeProgress
import com.example.ui.theme.CloudEmerald
import java.io.File

@Composable
internal fun SettingsInlineFeedbackBanner(
    feedback: InlineCardFeedback?,
    tag: String
) {
    if (feedback == null || feedback.message.isBlank()) return
    val accent = if (feedback.isError) MaterialTheme.colorScheme.error else CloudEmerald
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Text(
            text = feedback.message,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StorageSettingsCard(
    workspaceStatus: WorkspaceStatusSnapshot,
    workspaceRootInput: String,
    useCustomRomsInput: Boolean,
    customRomsInput: String,
    useCustomMediaInput: Boolean,
    customMediaInput: String,
    useSecondaryRomsInput: Boolean,
    secondaryRomsInput: String,
    removableVolumes: List<String>,
    onWorkspaceRootChange: (String) -> Unit,
    onToggleCustomRoms: (Boolean) -> Unit,
    onCustomRomsChange: (String) -> Unit,
    onToggleCustomMedia: (Boolean) -> Unit,
    onCustomMediaChange: (String) -> Unit,
    onToggleSecondaryRoms: (Boolean) -> Unit,
    onSecondaryRomsChange: (String) -> Unit,
    onBrowseWorkspaceRoot: () -> Unit,
    onBrowseCustomRoms: () -> Unit,
    onBrowseCustomMedia: () -> Unit,
    onBrowseSecondaryRoms: () -> Unit,
    onCreateAllFolders: () -> Unit,
    onCreateRomFolders: () -> Unit,
    onCreateMediaFolders: () -> Unit,
    onSaveAndScan: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null,
    onSetTextEditing: (Boolean) -> Unit = {}
) {
    val navigator = LocalSettingsNavigator.current
    val defaultRomsPreview = File(
        workspaceRootInput.trim().ifBlank { "/storage/emulated/0/KoreDS" },
        KoreWorkspaceManager.ROMS_DIR_NAME
    ).path
    val defaultMediaPreview = File(
        workspaceRootInput.trim().ifBlank { "/storage/emulated/0/KoreDS" },
        KoreWorkspaceManager.MEDIA_DIR_NAME
    ).path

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
        Text(
            text = stringResource(R.string.settings_workspace_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Unified KoreDS Root Folder selector
        SettingsRowContainer(
            rowId = "workspace_root_input",
            onSetTextEditing = onSetTextEditing
        ) { _, _, focusRequester ->
            OutlinedTextField(
                value = workspaceRootInput,
                onValueChange = onWorkspaceRootChange,
                label = { Text(stringResource(R.string.settings_workspace_root_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsNavigableTextField(
                        rowId = "workspace_root_input",
                        navigator = navigator,
                        focusRequester = focusRequester,
                        onSetTextEditing = onSetTextEditing
                    )
                    .testTag("settings_workspace_root_input")
            )
        }

        SideEffect {
            navigator?.registerAction("browse_workspace_root", 0, onBrowseWorkspaceRoot)
        }
        SettingsRowContainer(rowId = "browse_workspace_root") { _, _, _ ->
            OutlinedButton(
                onClick = onBrowseWorkspaceRoot,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_browse_root_button")
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_browse_root))
            }
        }

        // Live Workspace Readiness Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag("settings_workspace_status_row")
        ) {
            WorkspaceStatusChip(
                label = "ROMs (${workspaceStatus.esdeRomFoldersCount}/${workspaceStatus.totalSupportedSystems})",
                ready = workspaceStatus.romsDirReady &&
                    workspaceStatus.esdeRomFoldersCount >= workspaceStatus.totalSupportedSystems
            )
            WorkspaceStatusChip(
                label = "Media (${workspaceStatus.esdeMediaFoldersCount}/${workspaceStatus.totalSupportedSystems})",
                ready = workspaceStatus.mediaDirReady &&
                    workspaceStatus.esdeMediaFoldersCount >= workspaceStatus.totalSupportedSystems
            )
            WorkspaceStatusChip(
                label = "console_covers",
                ready = workspaceStatus.coversDirReady
            )
            WorkspaceStatusChip(
                label = "updates",
                ready = workspaceStatus.updatesDirReady
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        // Three Dedicated ES-DE Folder Creation Buttons
        SideEffect {
            navigator?.registerAction("create_esde_folders", 0, onCreateAllFolders)
            navigator?.registerAction("create_esde_folders", 1, onCreateRomFolders)
            navigator?.registerAction("create_esde_folders", 2, onCreateMediaFolders)
        }
        SettingsRowContainer(rowId = "create_esde_folders") { isFocused, subIdx, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_esde_create_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Creates missing ES-DE system folders (n3ds, nds, gba, dreamcast, megadrive, ps2…) and all 10 ES-DE media subfolders without overwriting existing files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCreateAllFolders,
                        modifier = Modifier
                            .height(48.dp)
                            .settingsSubActionHighlight(isFocused && subIdx == 0)
                            .testTag("settings_create_all_esde_button")
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_esde_create_all))
                    }
                    FilledTonalButton(
                        onClick = onCreateRomFolders,
                        modifier = Modifier
                            .height(48.dp)
                            .settingsSubActionHighlight(isFocused && subIdx == 1)
                            .testTag("settings_create_esde_roms_button")
                    ) {
                        Icon(Icons.Default.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_esde_create_roms))
                    }
                    FilledTonalButton(
                        onClick = onCreateMediaFolders,
                        modifier = Modifier
                            .height(48.dp)
                            .settingsSubActionHighlight(isFocused && subIdx == 2)
                            .testTag("settings_create_esde_media_button")
                    ) {
                        Icon(Icons.Default.PermMedia, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_esde_create_media))
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        // Primary Custom ROMs Folder Override
        SettingsRowContainer(rowId = "use_custom_roms") { _, _, _ ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_custom_roms_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (useCustomRomsInput) {
                            stringResource(R.string.settings_custom_roms_desc)
                        } else {
                            "Default: $defaultRomsPreview"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = useCustomRomsInput,
                    onCheckedChange = onToggleCustomRoms,
                    modifier = Modifier.testTag("settings_custom_roms_switch")
                )
            }
        }

        if (useCustomRomsInput) {
            SettingsRowContainer(
                rowId = "custom_roms_input",
                onSetTextEditing = onSetTextEditing
            ) { _, _, focusRequester ->
                OutlinedTextField(
                    value = customRomsInput,
                    onValueChange = onCustomRomsChange,
                    label = { Text(stringResource(R.string.settings_root_path_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsNavigableTextField(
                            rowId = "custom_roms_input",
                            navigator = navigator,
                            focusRequester = focusRequester,
                            onSetTextEditing = onSetTextEditing
                        )
                        .testTag("settings_root_path_input")
                )
            }
            SideEffect {
                navigator?.registerAction("browse_custom_roms", 0, onBrowseCustomRoms)
            }
            SettingsRowContainer(rowId = "browse_custom_roms") { _, _, _ ->
                OutlinedButton(
                    onClick = onBrowseCustomRoms,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_browse_roms_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_browse_roms))
                }
            }
        }

        // Optional Secondary microSD ROMs Path
        SettingsRowContainer(rowId = "use_secondary_roms") { _, _, _ ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Secondary microSD ROMs Path",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Index ROMs split across internal storage and a microSD card (safely skipped if unmounted).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = useSecondaryRomsInput,
                    onCheckedChange = onToggleSecondaryRoms,
                    modifier = Modifier.testTag("settings_secondary_roms_switch")
                )
            }
        }

        if (useSecondaryRomsInput) {
            SettingsRowContainer(
                rowId = "secondary_roms_input",
                onSetTextEditing = onSetTextEditing
            ) { _, _, focusRequester ->
                OutlinedTextField(
                    value = secondaryRomsInput,
                    onValueChange = onSecondaryRomsChange,
                    label = { Text("Secondary ROMs Root (e.g. /storage/XXXX-XXXX/ROMs)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsNavigableTextField(
                            rowId = "secondary_roms_input",
                            navigator = navigator,
                            focusRequester = focusRequester,
                            onSetTextEditing = onSetTextEditing
                        )
                        .testTag("settings_secondary_roms_input")
                )
            }
            SideEffect {
                navigator?.registerAction("browse_secondary_roms", 0, onBrowseSecondaryRoms)
                removableVolumes.forEachIndexed { idx, volPath ->
                    val candidate = File(volPath, "ROMs").path
                    navigator?.registerAction("browse_secondary_roms", idx + 1) {
                        onSecondaryRomsChange(candidate)
                    }
                }
            }
            SettingsRowContainer(rowId = "browse_secondary_roms") { isFocused, subIdx, _ ->
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onBrowseSecondaryRoms,
                        modifier = Modifier
                            .height(48.dp)
                            .settingsSubActionHighlight(isFocused && subIdx == 0 && removableVolumes.isNotEmpty())
                            .testTag("settings_browse_secondary_roms_button")
                    ) {
                        Icon(Icons.Default.SdStorage, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Browse microSD")
                    }
                    removableVolumes.forEachIndexed { idx, volPath ->
                        val candidate = File(volPath, "ROMs").path
                        FilterChip(
                            selected = secondaryRomsInput.equals(candidate, ignoreCase = true),
                            onClick = { onSecondaryRomsChange(candidate) },
                            leadingIcon = { Icon(Icons.Default.SdStorage, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(File(volPath).name + "/ROMs") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .settingsSubActionHighlight(isFocused && subIdx == idx + 1)
                        )
                    }
                }
            }
        }

        // Custom Scraped Media Folder Override
        SettingsRowContainer(rowId = "use_custom_media") { _, _, _ ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.settings_custom_media_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (useCustomMediaInput) {
                            stringResource(R.string.settings_custom_media_desc)
                        } else {
                            "Default: $defaultMediaPreview"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = useCustomMediaInput,
                    onCheckedChange = onToggleCustomMedia,
                    modifier = Modifier.testTag("settings_custom_media_switch")
                )
            }
        }

        if (useCustomMediaInput) {
            SettingsRowContainer(
                rowId = "custom_media_input",
                onSetTextEditing = onSetTextEditing
            ) { _, _, focusRequester ->
                OutlinedTextField(
                    value = customMediaInput,
                    onValueChange = onCustomMediaChange,
                    label = { Text(stringResource(R.string.settings_media_path_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .settingsNavigableTextField(
                            rowId = "custom_media_input",
                            navigator = navigator,
                            focusRequester = focusRequester,
                            onSetTextEditing = onSetTextEditing
                        )
                        .testTag("settings_media_path_input")
                )
            }
            SideEffect {
                navigator?.registerAction("browse_custom_media", 0, onBrowseCustomMedia)
            }
            SettingsRowContainer(rowId = "browse_custom_media") { _, _, _ ->
                OutlinedButton(
                    onClick = onBrowseCustomMedia,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("settings_browse_media_button")
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_browse_media))
                }
            }
        }

        SideEffect {
            navigator?.registerAction("save_and_scan", 0, onSaveAndScan)
        }
        SettingsRowContainer(rowId = "save_and_scan") { _, _, _ ->
            Button(
                onClick = onSaveAndScan,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("settings_save_scan_button")
            ) {
                Text(stringResource(R.string.settings_save_and_scan))
            }
        }
        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_storage"
        )
    }
}

@Composable
private fun WorkspaceStatusChip(
    label: String,
    ready: Boolean
) {
    val accent = if (ready) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (ready) {
            CloudEmerald.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(1.dp, accent.copy(alpha = if (ready) 0.55f else 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (ready) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScraperSettingsCard(
    scrapeProgress: ScrapeProgress,
    onScrapeMissing: () -> Unit,
    onRescrapeAll: () -> Unit,
    onCancelScrape: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null
) {
    val navigator = LocalSettingsNavigator.current
    SideEffect {
        if (scrapeProgress.isScraping) {
            navigator?.registerAction("scraper_actions", 0, onCancelScrape)
        } else {
            navigator?.registerAction("scraper_actions", 0, onScrapeMissing)
            navigator?.registerAction("scraper_actions", 1, onRescrapeAll)
        }
    }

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
            text = "4-way parallel Libretro scraper • Saves box art & title screens offline inside downloaded_media/<system>/covers & titlescreens (ES-DE standard).",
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
        SettingsRowContainer(rowId = "scraper_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onScrapeMissing,
                    enabled = !scrapeProgress.isScraping,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && !scrapeProgress.isScraping && subIdx == 0)
                        .testTag("settings_scrape_missing_button")
                ) {
                    Text(stringResource(R.string.settings_scrape_missing))
                }
                OutlinedButton(
                    onClick = onRescrapeAll,
                    enabled = !scrapeProgress.isScraping,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && !scrapeProgress.isScraping && subIdx == 1)
                ) {
                    Text(stringResource(R.string.settings_rescrape_all))
                }
                if (scrapeProgress.isScraping) {
                    OutlinedButton(
                        onClick = onCancelScrape,
                        modifier = Modifier
                            .height(48.dp)
                            .settingsSubActionHighlight(isFocused && subIdx == 0)
                            .testTag("settings_cancel_scrape_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancel Scrape")
                    }
                }
            }
        }
        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_scraper"
        )
    }
}

/**
 * Unified Backup & Config Hub combining Full Backup (`koreds_backup.json`) and
 * Emulator Rules (`emulators.json`) in one Settings card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BackupAndConfigHubCard(
    workspaceRootPath: String,
    onExportFullBackup: () -> Unit,
    onPrepareFullBackupRestore: () -> Unit,
    onExportEmulatorConfig: () -> Unit,
    onImportEmulatorConfig: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null
) {
    val navigator = LocalSettingsNavigator.current
    SideEffect {
        navigator?.registerAction("full_backup_actions", 0, onExportFullBackup)
        navigator?.registerAction("full_backup_actions", 1, onPrepareFullBackupRestore)
        navigator?.registerAction("emulator_json_actions", 0, onExportEmulatorConfig)
        navigator?.registerAction("emulator_json_actions", 1, onImportEmulatorConfig)
    }

    SettingsCard(
        title = "Backup & Portable Config Hub",
        icon = {
            Icon(
                Icons.Default.Backup,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        Text(
            text = "Export or restore all non-secret settings, Favorites, Custom Collections, playtime, custom titles, and emulator rules to $workspaceRootPath/koreds_backup.json (API keys & tokens are excluded).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsRowContainer(rowId = "full_backup_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onExportFullBackup,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 0)
                        .testTag("settings_export_full_backup_button")
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Full Backup")
                }
                FilledTonalButton(
                    onClick = onPrepareFullBackupRestore,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 1)
                        .testTag("settings_restore_full_backup_button")
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore Full Backup")
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        Text(
            text = "Emulator Rules Only (emulators.json)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        SettingsRowContainer(rowId = "emulator_json_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onExportEmulatorConfig,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 0)
                ) {
                    Text("Export emulators.json")
                }
                OutlinedButton(
                    onClick = onImportEmulatorConfig,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 1)
                ) {
                    Text("Import emulators.json")
                }
            }
        }
        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_backup"
        )
    }
}

/**
 * One-tap Storage Maintenance Cleaner for Coil poster caches and old downloaded update APKs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StorageMaintenanceCard(
    snapshot: StorageMaintenanceSnapshot,
    onClearImageCache: () -> Unit,
    onClearUpdateApks: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null
) {
    val navigator = LocalSettingsNavigator.current
    val hasOldApks = snapshot.updateApksCount > 0
    SideEffect {
        navigator?.registerAction("storage_maintenance_actions", 0, onClearImageCache)
        if (hasOldApks) {
            navigator?.registerAction("storage_maintenance_actions", 1, onClearUpdateApks)
        }
    }

    SettingsCard(
        title = "Storage Maintenance Cleaner",
        icon = {
            Icon(
                Icons.Default.CleaningServices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        Text(
            text = "Safely reclaim space from cached poster thumbnails and old downloaded GitHub update APKs without touching your ROMs or ES-DE artwork.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SettingsRowContainer(rowId = "storage_maintenance_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onClearImageCache,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 0 && hasOldApks)
                        .testTag("settings_clear_image_cache_button")
                ) {
                    Text("Clear Image Cache (${KoreFormatters.formatBytes(snapshot.imageCacheBytes, zeroPlaceholder = "0 B")})")
                }
                OutlinedButton(
                    onClick = onClearUpdateApks,
                    enabled = hasOldApks,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 1 && hasOldApks)
                        .testTag("settings_clear_update_apks_button")
                ) {
                    Text(
                        if (hasOldApks) {
                            "Delete ${snapshot.updateApksCount} Old APK(s) (${KoreFormatters.formatBytes(snapshot.updateApksBytes, zeroPlaceholder = "0 B")})"
                        } else {
                            "No Old Update APKs"
                        }
                    )
                }
            }
        }
        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_maintenance"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmulatorManagerSettingsCard(
    installedEmulatorCount: Int,
    detectedRetroArchCoreCount: Int,
    manualOverrideCount: Int,
    isScanningEmulators: Boolean,
    onOpenEmulatorManager: () -> Unit,
    onAutoScanNow: () -> Unit,
    inlineFeedback: InlineCardFeedback? = null
) {
    val navigator = LocalSettingsNavigator.current
    SideEffect {
        navigator?.registerAction("emulator_actions", 0, onOpenEmulatorManager)
        if (!isScanningEmulators) {
            navigator?.registerAction("emulator_actions", 1, onAutoScanNow)
        }
    }

    SettingsCard(
        title = stringResource(R.string.settings_section_emulators),
        icon = {
            Icon(
                Icons.Default.SportsEsports,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        Text(
            text = stringResource(R.string.settings_emulators_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WorkspaceStatusChip(
                label = "$installedEmulatorCount Emulators",
                ready = installedEmulatorCount > 0
            )
            WorkspaceStatusChip(
                label = "$detectedRetroArchCoreCount RA Cores",
                ready = detectedRetroArchCoreCount > 0
            )
            WorkspaceStatusChip(
                label = "$manualOverrideCount Manual",
                ready = manualOverrideCount > 0
            )
        }
        SettingsRowContainer(rowId = "emulator_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenEmulatorManager,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 0 && !isScanningEmulators)
                        .testTag("settings_open_emulator_manager_button")
                ) {
                    Text(stringResource(R.string.settings_open_emulator_manager))
                }
                OutlinedButton(
                    onClick = onAutoScanNow,
                    enabled = !isScanningEmulators,
                    modifier = Modifier
                        .height(48.dp)
                        .settingsSubActionHighlight(isFocused && subIdx == 1 && !isScanningEmulators)
                        .testTag("settings_emulator_autoscan_button")
                ) {
                    Text(
                        if (isScanningEmulators) "Scanning…"
                        else stringResource(R.string.settings_emulator_autoscan_now)
                    )
                }
            }
        }
        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_emulators"
        )
    }
}
