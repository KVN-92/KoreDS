package com.example.ui.dualscreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.util.KoreFormatters
import com.example.data.local.GameEntity
import com.example.data.local.RommAuthMode
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.RommPlatform
import com.example.data.remote.RommRomItem
import com.example.model.ConsoleCatalog
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.consoleAccentColor
import java.util.Locale

/**
 * Pure Cloud Library (RomM) Companion View:
 * - When unauthenticated: provides a Dual-Screen Quick Touch Login Helper for effortless thumb typing.
 * - When signed in: pure Platform Sync Coverage or ROM Synopsis, Metadata, File Size & Screenshots Inspector
 *   (all browse/download actions live on primary controller bindings; transfer queues live on Downloads).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudCompanionView(
    isRommConfigured: Boolean,
    initialBaseUrl: String = "",
    initialAuthMode: RommAuthMode = RommAuthMode.OAUTH,
    initialUsername: String = "",
    isAuthenticating: Boolean = false,
    authErrorMessage: String? = null,
    selectedPlatform: RommPlatform?,
    highlightedPlatform: RommPlatform?,
    highlightedRom: RommRomItem?,
    isLoadingRomDetail: Boolean,
    localGames: List<GameEntity>,
    downloads: List<RommDownloadTask>,
    hapticsEnabled: Boolean,
    onLogin: (baseUrl: String, authMode: RommAuthMode, username: String, password: String, apiToken: String) -> Unit = { _, _, _, _, _ -> },
    onStartTouchEditing: () -> Unit = {},
    onFinishTouchEditing: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!isRommConfigured) {
        val clipboardManager = LocalClipboardManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        var baseUrl by rememberSaveable(initialBaseUrl) { mutableStateOf(initialBaseUrl) }
        var authMode by rememberSaveable(initialAuthMode) { mutableStateOf(initialAuthMode) }
        var username by rememberSaveable(initialUsername) { mutableStateOf(initialUsername) }
        var password by rememberSaveable { mutableStateOf("") }
        var apiToken by rememberSaveable { mutableStateOf("") }
        var showSecret by remember { mutableStateOf(false) }

        val dismissTouchIme: () -> Unit = {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            onFinishTouchEditing()
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(8.dp)
                .testTag("companion_cloud_touch_login"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = null,
                    tint = CloudEmerald,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Touch RomM Sign-In",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Type with thumbs here or use controller cursor on the main screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = authMode == RommAuthMode.OAUTH,
                    onClick = { authMode = RommAuthMode.OAUTH },
                    label = { Text("Username & Password") },
                    modifier = Modifier.testTag("companion_cloud_mode_oauth")
                )
                FilterChip(
                    selected = authMode == RommAuthMode.API_TOKEN,
                    onClick = { authMode = RommAuthMode.API_TOKEN },
                    label = { Text("API Token (rmm_)") },
                    modifier = Modifier.testTag("companion_cloud_mode_token")
                )
            }

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("Server URL (e.g. https://romm.lan)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { dismissTouchIme() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onStartTouchEditing() }
                    .testTag("companion_cloud_url_input")
            )

            if (authMode == RommAuthMode.OAUTH) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("RomM Username") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { dismissTouchIme() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) onStartTouchEditing() }
                        .testTag("companion_cloud_user_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("RomM Password") },
                    singleLine = true,
                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { dismissTouchIme() }),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                        password = it
                                    }
                                },
                                modifier = Modifier.focusProperties { canFocus = false }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste password",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { showSecret = !showSecret },
                                modifier = Modifier.focusProperties { canFocus = false }
                            ) {
                                Icon(
                                    imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showSecret) "Hide password" else "Show password",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) onStartTouchEditing() }
                        .testTag("companion_cloud_password_input")
                )
            } else {
                OutlinedTextField(
                    value = apiToken,
                    onValueChange = { apiToken = it },
                    label = { Text("Client API Token (rmm_...)") },
                    singleLine = true,
                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { dismissTouchIme() }),
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                        apiToken = it
                                    }
                                },
                                modifier = Modifier.focusProperties { canFocus = false }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste API token",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { showSecret = !showSecret },
                                modifier = Modifier.focusProperties { canFocus = false }
                            ) {
                                Icon(
                                    imageVector = if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showSecret) "Hide API token" else "Show API token",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) onStartTouchEditing() }
                        .testTag("companion_cloud_token_input")
                )
            }

            if (!authErrorMessage.isNullOrBlank()) {
                Text(
                    text = authErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            CompanionThumbPillButton(
                text = if (isAuthenticating) "Connecting…" else "Connect to RomM",
                icon = Icons.Default.Cloud,
                hapticsEnabled = hapticsEnabled,
                onClick = {
                    if (!isAuthenticating) {
                        dismissTouchIme()
                        onLogin(baseUrl, authMode, username, password, apiToken)
                    }
                },
                containerColor = CloudEmerald,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_cloud_connect_button")
            )
        }
        return
    }

    val romAccent = highlightedRom?.let { rom ->
        consoleAccentColor(ConsoleCatalog.getBySlug(rom.mappedLocalSlug)?.accentColorHex ?: 0xFF00E676)
    } ?: CloudEmerald

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .testTag("companion_cloud_view")
    ) {
        if (selectedPlatform != null && highlightedRom != null) {
            BlurredArtworkBackdrop(
                artModel = highlightedRom.coverUrl,
                accentColor = romAccent
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedPlatform != null && highlightedRom != null) {
                val rom = highlightedRom
                val isDownloadedLocally = localGames.any { local ->
                    local.consoleSlug == rom.mappedLocalSlug &&
                        (local.fileName.equals(rom.fileName, ignoreCase = true) ||
                            local.title.equals(rom.name, ignoreCase = true))
                }
                val activeTask = downloads.firstOrNull { it.romId == rom.id }
                val isDownloading = activeTask?.status == DownloadStatus.DOWNLOADING ||
                    activeTask?.status == DownloadStatus.QUEUED

                // Pure ROM Title & File Telemetry Header
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeLabel = if (rom.fileSizeBytes > 0L) {
                            " • ${KoreFormatters.formatBytes(rom.fileSizeBytes)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "${rom.mappedLocalSlug.uppercase(Locale.US)}$sizeLabel",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = romAccent
                        )
                        if (isDownloadedLocally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = CloudEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Saved locally",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CloudEmerald
                                )
                            }
                        } else if (isDownloading && activeTask != null) {
                            Text(
                                text = if (activeTask.status == DownloadStatus.DOWNLOADING) {
                                    "Downloading ${(activeTask.progressFraction * 100).toInt()}%"
                                } else {
                                    "Queued"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CloudEmerald
                            )
                        }
                    }

                    Text(
                        text = rom.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val metaChips = buildList {
                            rom.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
                            rom.publisher?.takeIf { it.isNotBlank() }?.let { add(it) }
                            addAll(rom.genres.take(3))
                            addAll(rom.regions.take(2))
                        }
                        if (metaChips.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                metaChips.forEach { label ->
                                    Surface(
                                        color = romAccent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, romAccent.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.companion_cloud_synopsis),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = romAccent
                                )
                                when {
                                    isLoadingRomDetail && rom.summary.isNullOrBlank() -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Text(
                                                text = "Loading full RomM metadata…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    !rom.summary.isNullOrBlank() -> {
                                        Text(
                                            text = rom.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }

                                    else -> {
                                        Text(
                                            text = stringResource(R.string.companion_cloud_no_synopsis),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (rom.screenshotUrls.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.companion_cloud_screenshots),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 12.dp)
                            ) {
                                items(rom.screenshotUrls.take(6)) { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "${rom.name} screenshot",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .height(92.dp)
                                            .aspectRatio(16f / 10f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                    BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
                }
            } else if (highlightedPlatform != null) {
                val platform = highlightedPlatform
                val localCount = localGames.count { it.consoleSlug == platform.mappedLocalSlug }
                val totalCloud = platform.romCount.coerceAtLeast(0)
                val syncRatio = if (totalCloud > 0) {
                    (localCount.toFloat() / totalCloud.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val consoleSystem = ConsoleCatalog.getBySlug(platform.mappedLocalSlug)
                val accent = consoleAccentColor(consoleSystem?.accentColorHex ?: 0xFF00E676)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "LOCAL SYNC COVERAGE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                            Text(
                                text = consoleSystem?.displayName ?: platform.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$localCount local / $totalCloud cloud ROMs",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${(syncRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CloudEmerald
                                )
                            }
                            LinearProgressIndicator(
                                progress = { syncRatio },
                                color = CloudEmerald,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Destination: /ROMs/${platform.mappedLocalSlug}/ • Emulator: ${ConsoleCatalog.defaultPresetForConsole(platform.mappedLocalSlug)?.displayName ?: "System Intent"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Open this platform on the main display and highlight any ROM to read its full synopsis, metadata, and screenshots here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Select a RomM platform on the primary screen to inspect sync coverage and ROM metadata.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
