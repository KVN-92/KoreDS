package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameEntity
import com.example.data.remote.ScrapeProgress
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorPreset
import com.example.ui.ConsoleFolderItem
import com.example.ui.GameSortOrder
import com.example.ui.MissingEmulatorPrompt
import com.example.ui.components.ConsoleFolderCard
import com.example.ui.components.GamePosterCard
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.consoleAccentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalLibraryScreen(
    consoleFolders: List<ConsoleFolderItem>,
    selectedConsoleSlug: String?,
    activeConsoleGames: List<GameEntity>,
    allGames: List<GameEntity>,
    highlightedConsoleSlug: String?,
    highlightedGame: GameEntity?,
    searchQuery: String,
    sortOrder: GameSortOrder,
    isScanning: Boolean,
    hasAllFilesAccess: Boolean,
    hapticsEnabled: Boolean,
    isDualCompanionVisible: Boolean,
    scrapeProgress: ScrapeProgress,
    installedApps: List<InstalledAppInfo>,
    missingEmulatorPrompt: MissingEmulatorPrompt?,
    onSearchQueryChanged: (String) -> Unit,
    onSortOrderChanged: (GameSortOrder) -> Unit,
    onConsoleFocused: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onCloseConsole: () -> Unit,
    onGameFocused: (GameEntity) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onScrapeSingleGame: (GameEntity) -> Unit,
    onScrapeConsoleOrAll: (String?) -> Unit,
    onScanFolders: () -> Unit,
    onGenerateSlugFolders: () -> Unit,
    onToggleAndroidApp: (InstalledAppInfo, Boolean) -> Unit,
    onSetCustomConsoleCover: (String, String?) -> Unit,
    onAssignConsoleEmulator: (String, String?, String?) -> Unit,
    onAssignGameEmulatorAndLaunch: (GameEntity, String) -> Unit,
    onDismissMissingEmulator: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onRefreshStoragePermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAndroidPicker by remember { mutableStateOf(false) }
    var consoleEmulatorDialogSlug by remember { mutableStateOf<String?>(null) }
    var singleGameEmulatorPicker by remember { mutableStateOf<GameEntity?>(null) }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshStoragePermission()
        onScanFolders()
    }

    val customCoverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val slug = selectedConsoleSlug ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSetCustomConsoleCover(slug, uri.toString())
        }
    }

    if (selectedConsoleSlug != null) {
        BackHandler { onCloseConsole() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        if (isScanning || scrapeProgress.isScraping) {
            Spacer(modifier = Modifier.height(6.dp))
            if (scrapeProgress.isScraping && scrapeProgress.total > 0) {
                LinearProgressIndicator(
                    progress = { scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        if (selectedConsoleSlug == null) {
            // TOP-LEVEL CONSOLE FOLDERS VIEW
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text(stringResource(R.string.search_games_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("local_search_input")
                )

                FilledTonalButton(
                    onClick = onScanFolders,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("scan_folders_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.local_scan_library))
                }

                OutlinedButton(
                    onClick = { onScrapeConsoleOrAll(null) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("scrape_all_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.local_scrape_art))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val totalIndexedGames = allGames.size
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("console_folders_grid")
            ) {
                if (totalIndexedGames == 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        OnboardingHeroCard(
                            hasAllFilesAccess = hasAllFilesAccess,
                            onRequestAllFilesAccess = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching { storagePermissionLauncher.launch(intent) }
                                        .onFailure {
                                            storagePermissionLauncher.launch(
                                                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                            )
                                        }
                                } else {
                                    onNavigateToSettings()
                                }
                            },
                            onGenerateFolders = onGenerateSlugFolders,
                            onCurateAndroidApps = { showAndroidPicker = true },
                            onOpenSettings = onNavigateToSettings
                        )
                    }
                } else {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stringResource(R.string.local_consoles_header)} • $totalIndexedGames Titles",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { showAndroidPicker = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("curate_android_button")
                            ) {
                                Icon(Icons.Default.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.local_add_android_games))
                            }
                        }
                    }
                }

                items(consoleFolders, key = { it.system.slug }) { folder ->
                    ConsoleFolderCard(
                        item = folder,
                        isHighlighted = highlightedConsoleSlug == folder.system.slug,
                        hapticsEnabled = hapticsEnabled,
                        onFocused = { onConsoleFocused(folder.system.slug) },
                        onClick = { onOpenConsole(folder.system.slug) }
                    )
                }
            }
        } else {
            // INSIDE A SPECIFIC CONSOLE FOLDER -> GAMES GRID
            val system = ConsoleCatalog.getBySlug(selectedConsoleSlug)
            val accent = consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onCloseConsole,
                        modifier = Modifier.testTag("back_to_consoles_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.legend_back)
                        )
                    }
                    Column {
                        Text(
                            text = system?.displayName ?: selectedConsoleSlug.uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeConsoleGames.size} Games • /${selectedConsoleSlug}/",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (system?.isVirtualAndroid == true) {
                        FilledTonalButton(
                            onClick = { showAndroidPicker = true },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Default.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.local_add_android_games))
                        }
                    } else {
                        IconButton(
                            onClick = {
                                customCoverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("custom_console_cover_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = stringResource(R.string.game_custom_console_cover)
                            )
                        }
                        IconButton(
                            onClick = { consoleEmulatorDialogSlug = selectedConsoleSlug },
                            modifier = Modifier.testTag("console_emulator_preset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = stringResource(R.string.game_change_emulator)
                            )
                        }
                        IconButton(
                            onClick = { onScrapeConsoleOrAll(selectedConsoleSlug) },
                            modifier = Modifier.testTag("scrape_console_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = stringResource(R.string.local_scrape_art)
                            )
                        }
                    }
                }
            }

            // Sort & Filter Row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                FilterChip(
                    selected = sortOrder == GameSortOrder.TITLE,
                    onClick = { onSortOrderChanged(GameSortOrder.TITLE) },
                    label = { Text(stringResource(R.string.sort_by_title)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = sortOrder == GameSortOrder.RECENTLY_PLAYED,
                    onClick = { onSortOrderChanged(GameSortOrder.RECENTLY_PLAYED) },
                    label = { Text(stringResource(R.string.sort_by_recent)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = sortOrder == GameSortOrder.MOST_PLAYED,
                    onClick = { onSortOrderChanged(GameSortOrder.MOST_PLAYED) },
                    label = { Text(stringResource(R.string.sort_by_most_played)) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (activeConsoleGames.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (system?.isVirtualAndroid == true) {
                                "No native Android games added yet"
                            } else {
                                "No ${system?.displayName ?: selectedConsoleSlug} ROMs found"
                            },
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = if (system?.isVirtualAndroid == true) {
                                "Tap 'Curate Android Games' to select installed titles to showcase in KoreDS."
                            } else {
                                "Drop ${system?.extensions?.joinToString(", ") { ".$it" }.orEmpty()} files into your /${selectedConsoleSlug}/ folder or download them from your RomM server in Cloud Library."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (system?.isVirtualAndroid == true) {
                            Button(
                                onClick = { showAndroidPicker = true },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(stringResource(R.string.local_add_android_games))
                            }
                        } else {
                            FilledTonalButton(
                                onClick = onScanFolders,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(stringResource(R.string.local_scan_library))
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 142.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("console_games_grid")
                ) {
                    items(activeConsoleGames, key = { it.id }) { game ->
                        GamePosterCard(
                            game = game,
                            consoleSystem = system,
                            isHighlighted = highlightedGame?.id == game.id,
                            hapticsEnabled = hapticsEnabled,
                            onFocused = { onGameFocused(game) },
                            onClick = {
                                if (highlightedGame?.id == game.id || isDualCompanionVisible) {
                                    onLaunchGame(game)
                                } else {
                                    onGameFocused(game)
                                }
                            }
                        )
                    }
                }

                // Single-Screen Responsive Selected-Game Action Dock (auto-shown when 2nd screen & split simulator are off)
                if (!isDualCompanionVisible && highlightedGame != null) {
                    SingleScreenGameDock(
                        game = highlightedGame,
                        onLaunch = { onLaunchGame(highlightedGame) },
                        onScrape = { onScrapeSingleGame(highlightedGame) },
                        onSetEmulator = { singleGameEmulatorPicker = highlightedGame }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    // Curate Installed Android Apps Dialog
    if (showAndroidPicker) {
        val includedPackages = remember(allGames) {
            allGames.filter { it.isAndroidApp }.map { it.filePath }.toSet()
        }
        InstalledAndroidPickerDialog(
            apps = installedApps,
            includedPackages = includedPackages,
            onToggleApp = onToggleAndroidApp,
            onDismiss = { showAndroidPicker = false }
        )
    }

    // Per-Console Default Emulator Preset Dialog
    consoleEmulatorDialogSlug?.let { slug ->
        val folder = consoleFolders.firstOrNull { it.system.slug == slug }
        ConsoleEmulatorPresetDialog(
            consoleSlug = slug,
            currentPresetId = folder?.preferredPresetId,
            currentCustomPackage = folder?.customEmulatorPackage,
            installedApps = installedApps,
            onSelectPreset = { presetId, customPkg ->
                onAssignConsoleEmulator(slug, presetId, customPkg)
                consoleEmulatorDialogSlug = null
            },
            onDismiss = { consoleEmulatorDialogSlug = null }
        )
    }

    // Missing Emulator Prompt OR Per-Game Emulator Override Picker
    val activeMissingPrompt = missingEmulatorPrompt
        ?: singleGameEmulatorPicker?.let { game ->
            MissingEmulatorPrompt(
                game = game,
                recommendedPresets = ConsoleCatalog.presetsForConsole(game.consoleSlug),
                installedApps = installedApps
            )
        }

    if (activeMissingPrompt != null) {
        MissingEmulatorPickerDialog(
            prompt = activeMissingPrompt,
            isMissingAlert = missingEmulatorPrompt != null,
            onPickPackage = { pkg ->
                singleGameEmulatorPicker = null
                onAssignGameEmulatorAndLaunch(activeMissingPrompt.game, pkg)
            },
            onDismiss = {
                singleGameEmulatorPicker = null
                onDismissMissingEmulator()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingHeroCard(
    hasAllFilesAccess: Boolean,
    onRequestAllFilesAccess: () -> Unit,
    onGenerateFolders: () -> Unit,
    onCurateAndroidApps: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_koreds_hero_1797822169901),
                    contentDescription = "KoreDS Dual-Screen Illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(AmoledBlack.copy(alpha = 0.15f), AmoledBlack.copy(alpha = 0.92f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.local_empty_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.local_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!hasAllFilesAccess) {
                        Button(
                            onClick = onRequestAllFilesAccess,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("grant_storage_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.local_grant_storage))
                        }
                    }

                    FilledTonalButton(
                        onClick = onGenerateFolders,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("generate_slugs_button")
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.local_create_folder_structure))
                    }

                    OutlinedButton(
                        onClick = onCurateAndroidApps,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_curate_android_button")
                    ) {
                        Icon(Icons.Default.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.local_add_android_games))
                    }

                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.local_configure_folder))
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleScreenGameDock(
    game: GameEntity,
    onLaunch: () -> Unit,
    onScrape: () -> Unit,
    onSetEmulator: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Played ${game.launchCount}x • Tap Play to launch",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!game.isAndroidApp) {
                IconButton(onClick = onScrape) {
                    Icon(Icons.Default.ImageSearch, contentDescription = stringResource(R.string.game_rescrape_art))
                }
                IconButton(onClick = onSetEmulator) {
                    Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.game_change_emulator))
                }
            }
            Button(
                onClick = onLaunch,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("single_screen_launch_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play")
            }
        }
    }
}

@Composable
private fun InstalledAndroidPickerDialog(
    apps: List<InstalledAppInfo>,
    includedPackages: Set<String>,
    onToggleApp: (InstalledAppInfo, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(apps, filter) {
        if (filter.isBlank()) apps
        else apps.filter {
            it.label.contains(filter, ignoreCase = true) ||
                it.packageName.contains(filter, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Curate Installed Android Games") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Search installed apps…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = app.packageName in includedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleApp(app, !checked) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleApp(app, it) }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun ConsoleEmulatorPresetDialog(
    consoleSlug: String,
    currentPresetId: String?,
    currentCustomPackage: String?,
    installedApps: List<InstalledAppInfo>,
    onSelectPreset: (String?, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = remember(consoleSlug) { ConsoleCatalog.presetsForConsole(consoleSlug) }
    val installedSet = remember(installedApps) { installedApps.map { it.packageName }.toSet() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Default Emulator • ${consoleSlug.uppercase()}") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        text = "BUILT-IN PRESETS & RETROARCH CORES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(presets, key = { it.id }) { preset ->
                    val isInstalled = preset.packageName in installedSet
                    val selected = currentPresetId == preset.id
                    Surface(
                        onClick = { onSelectPreset(preset.id, null) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    preset.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isInstalled) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Installed",
                                    tint = CloudEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (installedApps.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "OR PICK ANY INSTALLED APP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(installedApps, key = { "custom_${it.packageName}" }) { app ->
                        val selected = currentCustomPackage == app.packageName
                        Surface(
                            onClick = { onSelectPreset(null, app.packageName) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun MissingEmulatorPickerDialog(
    prompt: MissingEmulatorPrompt,
    isMissingAlert: Boolean,
    onPickPackage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isMissingAlert) "Choose Installed Emulator"
                else "Assign Emulator for ${prompt.game.title}"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isMissingAlert && prompt.recommendedPresets.isNotEmpty()) {
                    Text(
                        text = "Recommended (${prompt.recommendedPresets.joinToString { it.displayName }}) was not detected. Select an installed app to open ${prompt.game.fileName}:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(prompt.installedApps, key = { it.packageName }) { app ->
                        Surface(
                            onClick = { onPickPackage(app.packageName) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
