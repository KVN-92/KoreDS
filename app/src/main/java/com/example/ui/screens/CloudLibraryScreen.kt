package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.GameEntity
import com.example.data.local.RommAuthMode
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.RommPlatform
import com.example.data.remote.RommRomItem
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import androidx.compose.ui.focus.FocusRequester
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.IllustratedServiceLoginCard
import com.example.ui.components.KoreCompactSearchToggleButton
import com.example.ui.components.KoreExpandableSearchField
import com.example.ui.components.ServiceLoginFieldSpec
import com.example.ui.components.ServiceLoginModeOption
import com.example.ui.components.formatBytes
import com.example.ui.components.iconForConsole
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import com.example.util.TitleNormalizer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

@Composable
fun CloudLibraryScreen(
    isRommConfigured: Boolean,
    rommServerUrl: String,
    rommUsername: String = "",
    rommAuthMode: RommAuthMode = RommAuthMode.OAUTH,
    platforms: List<RommPlatform>,
    selectedPlatform: RommPlatform?,
    cloudRoms: List<RommRomItem>,
    localGames: List<GameEntity>,
    downloads: List<RommDownloadTask>,
    isLoading: Boolean,
    errorMessage: String?,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    uiSoundsEnabled: Boolean = true,
    isTextEditing: Boolean = false,
    isDualCompanionVisible: Boolean = false,
    highlightedPlatformId: Int? = null,
    highlightedRomId: Int? = null,
    adaptiveLayout: KoreAdaptiveLayout,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    pageShortcutEvents: SharedFlow<com.example.feature.shell.PageShortcutAction> = remember { MutableSharedFlow() },
    focusSearchRequestTick: Int = 0,
    quickActionBarRequestTick: Int = 0,
    onSetTextEditing: (Boolean) -> Unit = {},
    onLogin: (
        baseUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        manualApiToken: String
    ) -> Unit = { _, _, _, _, _ -> },
    onSignOut: () -> Unit = {},
    onPlatformFocused: (RommPlatform) -> Unit = {},
    onRomFocused: (RommRomItem) -> Unit = {},
    onRefreshPlatforms: () -> Unit,
    onOpenPlatform: (RommPlatform) -> Unit,
    onClosePlatform: () -> Unit,
    onDownloadRom: (RommRomItem) -> Unit
) {
    var isEditingServer by rememberSaveable { mutableStateOf(false) }

    // Back only exits an open RomM platform or server-edit sheet; never switches top-level tabs
    BackHandler(enabled = selectedPlatform != null || (isRommConfigured && isEditingServer)) {
        if (isRommConfigured && isEditingServer) {
            isEditingServer = false
        } else if (selectedPlatform != null) {
            onClosePlatform()
        }
    }

    LaunchedEffect(isRommConfigured) {
        if (isRommConfigured) {
            isEditingServer = false
        }
    }

    // Tap X (Context Button) or secondary shortcut -> Sync / Refresh when signed in
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0 && isRommConfigured && !isEditingServer) {
            if (selectedPlatform != null) {
                onOpenPlatform(selectedPlatform)
            } else {
                onRefreshPlatforms()
            }
        }
    }
    LaunchedEffect(pageShortcutEvents, isRommConfigured, isEditingServer, selectedPlatform) {
        pageShortcutEvents.collect { shortcut ->
            if (shortcut == com.example.feature.shell.PageShortcutAction.TERTIARY_X &&
                isRommConfigured && !isEditingServer
            ) {
                if (selectedPlatform != null) {
                    onOpenPlatform(selectedPlatform)
                } else {
                    onRefreshPlatforms()
                }
            }
        }
    }

    val downloadedLookup = remember(localGames) {
        localGames.map { "${it.consoleSlug}::${it.fileName.lowercase()}" }.toSet()
    }
    val downloadedTitleLookup = remember(localGames) {
        localGames.map { "${it.consoleSlug}::${it.cleanSearchTitle}" }.toSet()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
    ) {
        if (!isRommConfigured || isEditingServer) {
            var draftUrl by rememberSaveable(rommServerUrl) { mutableStateOf(rommServerUrl) }
            var draftMethodName by rememberSaveable(rommAuthMode.name) {
                mutableStateOf(rommAuthMode.name)
            }
            var draftUsername by rememberSaveable(rommUsername) { mutableStateOf(rommUsername) }
            var draftPassword by rememberSaveable { mutableStateOf("") }
            var draftToken by rememberSaveable { mutableStateOf("") }

            val activeMethod = runCatching { RommAuthMode.valueOf(draftMethodName) }
                .getOrDefault(RommAuthMode.OAUTH)

            val loginFields = remember(
                activeMethod,
                draftUrl,
                draftUsername,
                draftPassword,
                draftToken
            ) {
                buildList {
                    add(
                        ServiceLoginFieldSpec(
                            id = "romm_server_url",
                            label = "RomM Server URL",
                            placeholder = "192.168.1.50:8080 or romm.example.com",
                            value = draftUrl,
                            onValueChange = { draftUrl = it },
                            testTag = "cloud_login_url_input",
                            keyboardType = KeyboardType.Uri
                        )
                    )
                    if (activeMethod == RommAuthMode.OAUTH) {
                        add(
                            ServiceLoginFieldSpec(
                                id = "romm_username",
                                label = "Username",
                                placeholder = "RomM username",
                                value = draftUsername,
                                onValueChange = { draftUsername = it },
                                testTag = "cloud_login_username_input"
                            )
                        )
                        add(
                            ServiceLoginFieldSpec(
                                id = "romm_password",
                                label = "Password",
                                placeholder = "RomM password",
                                value = draftPassword,
                                onValueChange = { draftPassword = it },
                                testTag = "cloud_login_password_input",
                                isSecret = true,
                                keyboardType = KeyboardType.Password
                            )
                        )
                    } else {
                        add(
                            ServiceLoginFieldSpec(
                                id = "romm_api_token",
                                label = "Bearer / Client API Token",
                                placeholder = "Paste RomM API token",
                                value = draftToken,
                                onValueChange = { draftToken = it },
                                testTag = "cloud_login_token_input",
                                isSecret = true,
                                keyboardType = KeyboardType.Password
                            )
                        )
                    }
                }
            }

            IllustratedServiceLoginCard(
                illustrationRes = R.drawable.img_cloud_neon_1797913648590,
                illustrationContentDescription = "RomM Cloud Server Neon Illustration",
                badgeLabel = "SELF-HOSTED ROMM CLOUD",
                title = stringResource(R.string.cloud_not_connected_title),
                subtitle = "Connect your RomM server to browse platforms and download games directly into your ES-DE console folders.",
                accentColor = CloudEmerald,
                modeOptions = listOf(
                    ServiceLoginModeOption(
                        id = RommAuthMode.OAUTH.name,
                        label = "Username & Password",
                        testTag = "cloud_mode_oauth_chip"
                    ),
                    ServiceLoginModeOption(
                        id = RommAuthMode.API_TOKEN.name,
                        label = "API Token",
                        testTag = "cloud_mode_token_chip"
                    )
                ),
                selectedModeId = activeMethod.name,
                onSelectMode = { draftMethodName = it },
                fields = loginFields,
                submitLabel = "Connect to RomM",
                submitIcon = Icons.Default.Cloud,
                submitTestTag = "cloud_connect_button",
                cancelEditLabel = if (isRommConfigured && isEditingServer) "Back to Cloud Library" else null,
                onCancelEdit = if (isRommConfigured && isEditingServer) {
                    { isEditingServer = false }
                } else {
                    null
                },
                isLoading = isLoading,
                errorMessage = errorMessage,
                isTextEditing = isTextEditing,
                hapticsEnabled = hapticsEnabled,
                uiSoundsEnabled = uiSoundsEnabled,
                gridNavEvents = gridNavEvents,
                onSetTextEditing = onSetTextEditing,
                onSubmit = {
                    onLogin(
                        draftUrl,
                        activeMethod,
                        draftUsername,
                        draftPassword,
                        draftToken
                    )
                }
            )
            return
        }

        Spacer(modifier = Modifier.height(if (adaptiveLayout.isCompactHeight) 6.dp else 10.dp))

        var searchQuery by rememberSaveable(selectedPlatform?.id) { mutableStateOf("") }
        var isSearchExpanded by remember(selectedPlatform?.id) { mutableStateOf(false) }
        val searchFocusRequester = remember { FocusRequester() }

        LaunchedEffect(focusSearchRequestTick) {
            if (focusSearchRequestTick > 0) {
                isSearchExpanded = true
                onSetTextEditing(true)
            }
        }

        val filteredPlatforms = remember(platforms, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) platforms else platforms.filter { it.name.contains(q, ignoreCase = true) }
        }
        val filteredRoms = remember(cloudRoms, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) cloudRoms else cloudRoms.filter {
                it.name.contains(q, ignoreCase = true) || it.fileName.contains(q, ignoreCase = true)
            }
        }

        // Signed-In Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (selectedPlatform != null) {
                    IconButton(
                        onClick = onClosePlatform,
                        modifier = Modifier.testTag("cloud_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.legend_back)
                        )
                    }
                }
                Column {
                    Text(
                        text = selectedPlatform?.name ?: stringResource(R.string.cloud_header),
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedPlatform != null) {
                            "${cloudRoms.size} Cloud ROMs • Saves into /${selectedPlatform.mappedLocalSlug}/"
                        } else {
                            rommServerUrl
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = CloudEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KoreCompactSearchToggleButton(
                    isExpanded = isSearchExpanded,
                    hasActiveQuery = searchQuery.isNotBlank(),
                    onToggle = {
                        val next = !(isSearchExpanded || searchQuery.isNotBlank())
                        isSearchExpanded = next
                        if (!next) {
                            searchQuery = ""
                            onSetTextEditing(false)
                        } else {
                            onSetTextEditing(true)
                        }
                    },
                    testTag = "cloud_search_toggle_button",
                    contentDescription = "Search cloud library",
                    accentColor = CloudEmerald
                )
                FilledTonalButton(
                    onClick = {
                        if (selectedPlatform != null) onOpenPlatform(selectedPlatform)
                        else onRefreshPlatforms()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_sync_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.cloud_refresh),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = { isEditingServer = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_edit_server_button")
                ) {
                    Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Server", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sign Out", maxLines = 1)
                }
            }
        }

        KoreExpandableSearchField(
            isExpanded = isSearchExpanded,
            query = searchQuery,
            placeholder = if (selectedPlatform != null) {
                "Search ${selectedPlatform.name} ROMs…"
            } else {
                "Search RomM platforms…"
            },
            onQueryChange = { searchQuery = it },
            onClose = {
                isSearchExpanded = false
                searchQuery = ""
            },
            focusRequester = searchFocusRequester,
            inputTestTag = "cloud_search_input",
            accentColor = CloudEmerald,
            onTextEditingChanged = onSetTextEditing
        )

        if (!isDualCompanionVisible && downloads.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            DownloadQueuePanel(downloads = downloads.takeLast(3))
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (selectedPlatform == null) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = adaptiveLayout.consoleMinCellWidth),
                verticalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                horizontalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("romm_platforms_grid")
            ) {
                items(filteredPlatforms, key = { it.id }) { platform ->
                    RommPlatformCard(
                        platform = platform,
                        isHighlighted = highlightedPlatformId == platform.id,
                        hapticsEnabled = hapticsEnabled,
                        cardHeight = adaptiveLayout.consoleCardHeight,
                        onFocused = { onPlatformFocused(platform) },
                        onClick = {
                            onPlatformFocused(platform)
                            onOpenPlatform(platform)
                        }
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = adaptiveLayout.gameMinCellWidth),
                verticalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                horizontalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("romm_roms_grid")
            ) {
                items(filteredRoms, key = { it.id }) { rom ->
                    val exactKey = "${rom.mappedLocalSlug}::${rom.fileName.lowercase()}"
                    val titleKey = "${rom.mappedLocalSlug}::${TitleNormalizer.normalizeForMatch(rom.name)}"
                    val isDownloaded = exactKey in downloadedLookup || titleKey in downloadedTitleLookup
                    val activeTask = downloads.firstOrNull { it.romId == rom.id }

                    RommGameCard(
                        rom = rom,
                        isHighlighted = highlightedRomId == rom.id,
                        isDownloaded = isDownloaded,
                        downloadTask = activeTask,
                        hapticsEnabled = hapticsEnabled,
                        onFocused = { onRomFocused(rom) },
                        onClick = {
                            if (isDualCompanionVisible && highlightedRomId != rom.id) {
                                onRomFocused(rom)
                            } else {
                                onDownloadRom(rom)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadQueuePanel(downloads: List<RommDownloadTask>) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.cloud_queue_header).uppercase(Locale.US),
                style = MaterialTheme.typography.labelMedium,
                color = CloudEmerald
            )
            downloads.forEach { task ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${task.title} → /${task.consoleSlug}/",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = when (task.status) {
                                DownloadStatus.QUEUED -> "QUEUED"
                                DownloadStatus.DOWNLOADING ->
                                    "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)}"
                                DownloadStatus.COMPLETED -> "SAVED"
                                DownloadStatus.FAILED -> "ERROR"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (task.status == DownloadStatus.FAILED) {
                                MaterialTheme.colorScheme.error
                            } else {
                                CloudEmerald
                            }
                        )
                    }
                    if (task.status == DownloadStatus.DOWNLOADING) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { task.progressFraction },
                            color = CloudEmerald,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    task.errorMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RommPlatformCard(
    platform: RommPlatform,
    isHighlighted: Boolean,
    hapticsEnabled: Boolean,
    cardHeight: Dp = 132.dp,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || isHighlighted
    val system = ConsoleCatalog.getBySlug(platform.mappedLocalSlug)
    val accent = consoleAccentColor(system?.accentColorHex ?: 0xFF10B981)
    val scale by animateFloatAsState(
        targetValue = if (active) 1.03f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "romm_platform_scale"
    )

    Card(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onFocused()
                }
            }
            .focusable()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            width = if (active) 2.5.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = cardHeight)
                .background(
                    Brush.linearGradient(listOf(accent.copy(alpha = 0.24f), ObsidianDeck))
                )
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = iconForConsole(platform.mappedLocalSlug),
                        contentDescription = platform.name,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Surface(color = MaterialTheme.colorScheme.surface, shape = CircleShape) {
                        Text(
                            text = "${platform.romCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CloudEmerald,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "/${platform.mappedLocalSlug}/",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = platform.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RommGameCard(
    rom: RommRomItem,
    isHighlighted: Boolean,
    isDownloaded: Boolean,
    downloadTask: RommDownloadTask?,
    hapticsEnabled: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || isHighlighted
    val system = ConsoleCatalog.getBySlug(rom.mappedLocalSlug)
    val accent = consoleAccentColor(system?.accentColorHex ?: 0xFF10B981)

    Card(
        modifier = Modifier
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onFocused()
                }
            }
            .focusable()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            width = if (active) 2.5.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.88f)
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), ObsidianDeck)))
            ) {
                if (!rom.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = rom.coverUrl,
                        contentDescription = rom.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .size(34.dp)
                            .align(Alignment.Center)
                    )
                }

                if (isDownloaded || downloadTask?.status == DownloadStatus.COMPLETED) {
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(bottomStart = 10.dp),
                        border = BorderStroke(1.dp, CloudEmerald),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = CloudEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.cloud_badge_downloaded),
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudEmerald,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Surface(
                        color = AmoledBlack.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(bottomStart = 10.dp),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = stringResource(R.string.cloud_download_rom),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(16.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = rom.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${formatBytes(rom.fileSizeBytes)} • /${rom.mappedLocalSlug}/",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (downloadTask?.status == DownloadStatus.DOWNLOADING) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { downloadTask.progressFraction },
                        color = CloudEmerald,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
