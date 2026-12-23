package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.di.InlineCardFeedback
import com.example.core.storage.KoreWorkspaceManager
import com.example.core.storage.StorageMaintenanceSnapshot
import com.example.core.storage.WorkspaceStatusSnapshot
import com.example.core.util.KoreFormatters
import com.example.data.remote.ScrapeProgress
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.io.File

@Composable
internal fun SettingsInlineFeedbackBanner(
    feedback: InlineCardFeedback?,
    tag: String
) {
    if (feedback == null || feedback.message.isBlank()) return
    val accent = if (feedback.isError) AlertCrimson else CloudEmerald
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Text(
            text = feedback.message,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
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
        subtitle = stringResource(R.string.settings_workspace_desc),
        icon = {
            Icon(
                Icons.Default.FolderOpen,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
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
        SettingsRowContainer(rowId = "browse_workspace_root") { isFocused, _, _ ->
            SettingsActionButton(
                label = stringResource(R.string.settings_browse_root),
                icon = Icons.Default.FolderOpen,
                style = SettingsActionButtonStyle.SECONDARY,
                isSubFocused = isFocused,
                onClick = {
                    navigator?.focusRowById("browse_workspace_root")
                    onBrowseWorkspaceRoot()
                },
                modifier = Modifier.testTag("settings_browse_root_button")
            )
        }

        // Live Workspace Readiness Chips
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .testTag("settings_workspace_status_row")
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

        SettingsDivider()

        // Three Dedicated ES-DE Folder Creation Buttons
        SideEffect {
            navigator?.registerAction("create_esde_folders", 0, onCreateAllFolders)
            navigator?.registerAction("create_esde_folders", 1, onCreateRomFolders)
            navigator?.registerAction("create_esde_folders", 2, onCreateMediaFolders)
        }
        SettingsRowContainer(rowId = "create_esde_folders") { isFocused, subIdx, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsSubsectionHeader(stringResource(R.string.settings_esde_create_title))
                Text(
                    text = "Creates missing ES-DE system folders (n3ds, nds, gba, dreamcast, megadrive, ps2…) and all 10 ES-DE media subfolders without overwriting existing files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsActionButton(
                        label = stringResource(R.string.settings_esde_create_all),
                        icon = Icons.Default.CreateNewFolder,
                        style = SettingsActionButtonStyle.PRIMARY,
                        isSubFocused = isFocused && subIdx == 0,
                        onClick = {
                            navigator?.focusRowById("create_esde_folders")
                            onCreateAllFolders()
                        },
                        modifier = Modifier.testTag("settings_create_all_esde_button")
                    )
                    SettingsActionButton(
                        label = stringResource(R.string.settings_esde_create_roms),
                        icon = Icons.Default.SportsEsports,
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = isFocused && subIdx == 1,
                        onClick = {
                            navigator?.focusRowById("create_esde_folders")
                            onCreateRomFolders()
                        },
                        modifier = Modifier.testTag("settings_create_esde_roms_button")
                    )
                    SettingsActionButton(
                        label = stringResource(R.string.settings_esde_create_media),
                        icon = Icons.Default.PermMedia,
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = isFocused && subIdx == 2,
                        onClick = {
                            navigator?.focusRowById("create_esde_folders")
                            onCreateMediaFolders()
                        },
                        modifier = Modifier.testTag("settings_create_esde_media_button")
                    )
                }
            }
        }

        SettingsDivider()

        // Primary Custom ROMs Folder Override
        SettingsFlatSwitchRow(
            rowId = "use_custom_roms",
            title = stringResource(R.string.settings_custom_roms_title),
            subtitle = if (useCustomRomsInput) {
                stringResource(R.string.settings_custom_roms_desc)
            } else {
                "Default: $defaultRomsPreview"
            },
            checked = useCustomRomsInput,
            onCheckedChange = onToggleCustomRoms,
            switchTestTag = "settings_custom_roms_switch"
        )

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
            SettingsRowContainer(rowId = "browse_custom_roms") { isFocused, _, _ ->
                SettingsActionButton(
                    label = stringResource(R.string.settings_browse_roms),
                    icon = Icons.Default.FolderOpen,
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused,
                    onClick = {
                        navigator?.focusRowById("browse_custom_roms")
                        onBrowseCustomRoms()
                    },
                    modifier = Modifier.testTag("settings_browse_roms_button")
                )
            }
        }

        // Optional Secondary microSD ROMs Path
        SettingsFlatSwitchRow(
            rowId = "use_secondary_roms",
            title = "Secondary microSD ROMs Path",
            subtitle = "Index ROMs split across internal storage and a microSD card (safely skipped if unmounted).",
            checked = useSecondaryRomsInput,
            onCheckedChange = onToggleSecondaryRoms,
            switchTestTag = "settings_secondary_roms_switch"
        )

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
                    SettingsActionButton(
                        label = "Browse microSD",
                        icon = Icons.Default.SdStorage,
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = isFocused && subIdx == 0,
                        onClick = {
                            navigator?.focusRowById("browse_secondary_roms")
                            onBrowseSecondaryRoms()
                        },
                        modifier = Modifier.testTag("settings_browse_secondary_roms_button")
                    )
                    removableVolumes.forEachIndexed { idx, volPath ->
                        val candidate = File(volPath, "ROMs").path
                        SettingsOptionPill(
                            label = File(volPath).name + "/ROMs",
                            selected = secondaryRomsInput.equals(candidate, ignoreCase = true),
                            isSubFocused = isFocused && subIdx == idx + 1,
                            leadingIcon = Icons.Default.SdStorage,
                            onClick = {
                                navigator?.focusRowById("browse_secondary_roms")
                                onSecondaryRomsChange(candidate)
                            }
                        )
                    }
                }
            }
        }

        // Custom Scraped Media Folder Override
        SettingsFlatSwitchRow(
            rowId = "use_custom_media",
            title = stringResource(R.string.settings_custom_media_title),
            subtitle = if (useCustomMediaInput) {
                stringResource(R.string.settings_custom_media_desc)
            } else {
                "Default: $defaultMediaPreview"
            },
            checked = useCustomMediaInput,
            onCheckedChange = onToggleCustomMedia,
            switchTestTag = "settings_custom_media_switch"
        )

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
            SettingsRowContainer(rowId = "browse_custom_media") { isFocused, _, _ ->
                SettingsActionButton(
                    label = stringResource(R.string.settings_browse_media),
                    icon = Icons.Default.FolderOpen,
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused,
                    onClick = {
                        navigator?.focusRowById("browse_custom_media")
                        onBrowseCustomMedia()
                    },
                    modifier = Modifier.testTag("settings_browse_media_button")
                )
            }
        }

        SettingsDivider()

        SideEffect {
            navigator?.registerAction("save_and_scan", 0, onSaveAndScan)
        }
        SettingsRowContainer(rowId = "save_and_scan") { isFocused, _, _ ->
            SettingsActionButton(
                label = stringResource(R.string.settings_save_and_scan),
                style = SettingsActionButtonStyle.PRIMARY,
                isSubFocused = isFocused,
                onClick = {
                    navigator?.focusRowById("save_and_scan")
                    onSaveAndScan()
                },
                modifier = Modifier.testTag("settings_save_scan_button")
            )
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
    SettingsStatusBadge(
        text = label,
        accent = if (ready) CloudEmerald else TextMuted,
        icon = Icons.Default.CheckCircle
    )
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
        subtitle = "4-way parallel Libretro scraper • Saves box art & title screens offline inside downloaded_media/<system>/covers & titlescreens (ES-DE standard).",
        icon = {
            Icon(
                Icons.Default.ImageSearch,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        if (scrapeProgress.isScraping && scrapeProgress.total > 0) {
            Text(
                text = "Scraping ${scrapeProgress.currentTitle} (${scrapeProgress.completed}/${scrapeProgress.total} • ${scrapeProgress.hits} matched)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = SettingsAccent,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            LinearProgressIndicator(
                progress = { scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat() },
                color = SettingsAccent,
                trackColor = SlateElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }
        SettingsRowContainer(rowId = "scraper_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    label = stringResource(R.string.settings_scrape_missing),
                    style = SettingsActionButtonStyle.PRIMARY,
                    enabled = !scrapeProgress.isScraping,
                    isSubFocused = isFocused && !scrapeProgress.isScraping && subIdx == 0,
                    onClick = {
                        navigator?.focusRowById("scraper_actions")
                        onScrapeMissing()
                    },
                    modifier = Modifier.testTag("settings_scrape_missing_button")
                )
                SettingsActionButton(
                    label = stringResource(R.string.settings_rescrape_all),
                    style = SettingsActionButtonStyle.SECONDARY,
                    enabled = !scrapeProgress.isScraping,
                    isSubFocused = isFocused && !scrapeProgress.isScraping && subIdx == 1,
                    onClick = {
                        navigator?.focusRowById("scraper_actions")
                        onRescrapeAll()
                    }
                )
                if (scrapeProgress.isScraping) {
                    SettingsActionButton(
                        label = "Cancel Scrape",
                        icon = Icons.Default.Close,
                        style = SettingsActionButtonStyle.DANGER,
                        isSubFocused = isFocused && subIdx == 0,
                        onClick = {
                            navigator?.focusRowById("scraper_actions")
                            onCancelScrape()
                        },
                        modifier = Modifier.testTag("settings_cancel_scrape_button")
                    )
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
        subtitle = "Export or restore all non-secret settings, Favorites, Custom Collections, playtime, custom titles, and emulator rules to $workspaceRootPath/koreds_backup.json (API keys & tokens are excluded).",
        icon = {
            Icon(
                Icons.Default.Backup,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        SettingsRowContainer(rowId = "full_backup_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    label = "Export Full Backup",
                    icon = Icons.Default.Backup,
                    style = SettingsActionButtonStyle.PRIMARY,
                    isSubFocused = isFocused && subIdx == 0,
                    onClick = {
                        navigator?.focusRowById("full_backup_actions")
                        onExportFullBackup()
                    },
                    modifier = Modifier.testTag("settings_export_full_backup_button")
                )
                SettingsActionButton(
                    label = "Restore Full Backup",
                    icon = Icons.Default.Restore,
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused && subIdx == 1,
                    onClick = {
                        navigator?.focusRowById("full_backup_actions")
                        onPrepareFullBackupRestore()
                    },
                    modifier = Modifier.testTag("settings_restore_full_backup_button")
                )
            }
        }

        SettingsDivider()
        SettingsSubsectionHeader("Emulator Rules Only (emulators.json)")

        SettingsRowContainer(rowId = "emulator_json_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    label = "Export emulators.json",
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused && subIdx == 0,
                    onClick = {
                        navigator?.focusRowById("emulator_json_actions")
                        onExportEmulatorConfig()
                    }
                )
                SettingsActionButton(
                    label = "Import emulators.json",
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused && subIdx == 1,
                    onClick = {
                        navigator?.focusRowById("emulator_json_actions")
                        onImportEmulatorConfig()
                    }
                )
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
        subtitle = "Safely reclaim space from cached poster thumbnails and old downloaded GitHub update APKs without touching your ROMs or ES-DE artwork.",
        icon = {
            Icon(
                Icons.Default.CleaningServices,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        SettingsRowContainer(rowId = "storage_maintenance_actions") { isFocused, subIdx, _ ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    label = "Clear Image Cache (${KoreFormatters.formatBytes(snapshot.imageCacheBytes, zeroPlaceholder = "0 B")})",
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused && subIdx == 0,
                    onClick = {
                        navigator?.focusRowById("storage_maintenance_actions")
                        onClearImageCache()
                    },
                    modifier = Modifier.testTag("settings_clear_image_cache_button")
                )
                SettingsActionButton(
                    label = if (hasOldApks) {
                        "Delete ${snapshot.updateApksCount} Old APK(s) (${KoreFormatters.formatBytes(snapshot.updateApksBytes, zeroPlaceholder = "0 B")})"
                    } else {
                        "No Old Update APKs"
                    },
                    style = if (hasOldApks) SettingsActionButtonStyle.DANGER else SettingsActionButtonStyle.SECONDARY,
                    enabled = hasOldApks,
                    isSubFocused = isFocused && subIdx == 1 && hasOldApks,
                    onClick = {
                        navigator?.focusRowById("storage_maintenance_actions")
                        onClearUpdateApks()
                    },
                    modifier = Modifier.testTag("settings_clear_update_apks_button")
                )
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
        subtitle = stringResource(R.string.settings_emulators_desc),
        icon = {
            Icon(
                Icons.Default.SportsEsports,
                contentDescription = null,
                tint = SettingsAccent
            )
        }
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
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
                SettingsActionButton(
                    label = stringResource(R.string.settings_open_emulator_manager),
                    style = SettingsActionButtonStyle.PRIMARY,
                    isSubFocused = isFocused && subIdx == 0,
                    onClick = {
                        navigator?.focusRowById("emulator_actions")
                        onOpenEmulatorManager()
                    },
                    modifier = Modifier.testTag("settings_open_emulator_manager_button")
                )
                SettingsActionButton(
                    label = if (isScanningEmulators) "Scanning…" else stringResource(R.string.settings_emulator_autoscan_now),
                    style = SettingsActionButtonStyle.SECONDARY,
                    enabled = !isScanningEmulators,
                    isSubFocused = isFocused && subIdx == 1 && !isScanningEmulators,
                    onClick = {
                        navigator?.focusRowById("emulator_actions")
                        onAutoScanNow()
                    },
                    modifier = Modifier.testTag("settings_emulator_autoscan_button")
                )
            }
        }
        SettingsInlineFeedbackBanner(
            feedback = inlineFeedback,
            tag = "settings_inline_feedback_emulators"
        )
    }
}
