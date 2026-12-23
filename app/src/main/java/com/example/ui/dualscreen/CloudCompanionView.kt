package com.example.ui.dualscreen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import java.util.Locale

/**
 * Atmospheric Cloud Library (RomM) Companion View:
 * - Unauthenticated: frosted Obsidian Quick Touch sign-in sheet.
 * - Platform focus: zero-scroll sync coverage card with capsule meter.
 * - ROM focus: blurred cover backdrop, screenshots strip ABOVE clamped tap-to-expand synopsis.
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

        var focusedFields by remember { mutableStateOf(emptySet<String>()) }
        androidx.compose.runtime.LaunchedEffect(focusedFields.isNotEmpty()) {
            if (focusedFields.isNotEmpty()) onStartTouchEditing() else onFinishTouchEditing()
        }
        androidx.compose.runtime.DisposableEffect(Unit) {
            onDispose { onFinishTouchEditing() }
        }
        val updateFieldFocus: (String, Boolean) -> Unit = { id, isFocused ->
            focusedFields = if (isFocused) focusedFields + id else focusedFields - id
        }

        val dismissTouchIme: () -> Unit = {
            focusedFields = emptySet()
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            onFinishTouchEditing()
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .testTag("companion_cloud_touch_login")
        ) {
            BlurredArtworkBackdrop(artModel = null, accentColor = CloudEmerald)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionGlassCard(
                    accentColor = CloudEmerald,
                    borderAccentAlpha = 0.36f,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cloud,
                            contentDescription = null,
                            tint = CloudEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick Touch RomM Sign-In",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Type with thumbs here or use controller on the main screen.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TextSecondary
                            )
                        }
                    }

                    CompanionSegmentedBar(
                        items = listOf(RommAuthMode.OAUTH, RommAuthMode.API_TOKEN),
                        selectedItem = authMode,
                        labelFor = { if (it == RommAuthMode.OAUTH) "User & Pass" else "API Token" },
                        onSelect = { authMode = it },
                        testTagFor = {
                            if (it == RommAuthMode.OAUTH) "companion_cloud_mode_oauth" else "companion_cloud_mode_token"
                        },
                        accentColor = CloudEmerald,
                        height = 32.dp
                    )

                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Server URL (e.g. https://romm.lan)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { dismissTouchIme() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { updateFieldFocus("url", it.isFocused) }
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
                                .onFocusChanged { updateFieldFocus("user", it.isFocused) }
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
                                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste password", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { showSecret = !showSecret },
                                        modifier = Modifier.focusProperties { canFocus = false }
                                    ) {
                                        Icon(
                                            if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showSecret) "Hide password" else "Show password",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { updateFieldFocus("password", it.isFocused) }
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
                                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste API token", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { showSecret = !showSecret },
                                        modifier = Modifier.focusProperties { canFocus = false }
                                    ) {
                                        Icon(
                                            if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (showSecret) "Hide API token" else "Show API token",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { updateFieldFocus("token", it.isFocused) }
                                .testTag("companion_cloud_token_input")
                        )
                    }

                    if (!authErrorMessage.isNullOrBlank()) {
                        Text(
                            text = authErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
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
                        contentColor = Color(0xFF04140D),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_cloud_connect_button")
                    )
                }
            }
        }
        return
    }

    val romAccent = highlightedRom?.let { rom ->
        consoleAccentColor(ConsoleCatalog.getBySlug(rom.mappedLocalSlug)?.accentColorHex ?: 0xFF00E676)
    } ?: highlightedPlatform?.let { platform ->
        consoleAccentColor(ConsoleCatalog.getBySlug(platform.mappedLocalSlug)?.accentColorHex ?: 0xFF00E676)
    } ?: CloudEmerald

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("companion_cloud_view")
    ) {
        BlurredArtworkBackdrop(
            artModel = if (selectedPlatform != null && highlightedRom != null) highlightedRom.coverUrl else null,
            accentColor = romAccent
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (selectedPlatform != null && highlightedRom != null) {
                val rom = highlightedRom
                var synopsisExpanded by remember(rom.id) { mutableStateOf(false) }
                val isDownloadedLocally = localGames.any { local ->
                    local.consoleSlug == rom.mappedLocalSlug &&
                        (local.fileName.equals(rom.fileName, ignoreCase = true) ||
                            local.title.equals(rom.name, ignoreCase = true))
                }
                val activeTask = downloads.firstOrNull { it.romId == rom.id }
                val isDownloading = activeTask?.status == DownloadStatus.DOWNLOADING ||
                    activeTask?.status == DownloadStatus.QUEUED

                // Header + single-line metadata chips
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeLabel = if (rom.fileSizeBytes > 0L) {
                            " • ${KoreFormatters.formatBytes(rom.fileSizeBytes)}"
                        } else ""
                        Text(
                            text = "${rom.mappedLocalSlug.uppercase(Locale.US)}$sizeLabel",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = romAccent
                        )
                        if (isDownloadedLocally) {
                            Surface(
                                shape = CircleShape,
                                color = CloudEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CloudEmerald, modifier = Modifier.size(11.dp))
                                    Text("Saved", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold), color = CloudEmerald)
                                }
                            }
                        } else if (isDownloading && activeTask != null) {
                            Text(
                                text = if (activeTask.status == DownloadStatus.DOWNLOADING) {
                                    "Downloading ${(activeTask.progressFraction * 100).toInt()}%"
                                } else "Queued",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = CloudEmerald
                            )
                        }
                    }

                    Text(
                        text = rom.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val metaChips = buildList {
                        rom.releaseYear?.takeIf { it.isNotBlank() }?.let { add(it) }
                        rom.publisher?.takeIf { it.isNotBlank() }?.let { add(it) }
                        addAll(rom.genres.take(2))
                        addAll(rom.regions.take(1))
                    }
                    if (metaChips.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(metaChips) { label ->
                                Surface(
                                    color = romAccent.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, romAccent.copy(alpha = 0.38f))
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Screenshots strip placed ABOVE clamped synopsis for immediate visual glance
                if (rom.screenshotUrls.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(rom.screenshotUrls.take(6)) { url ->
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = CompanionGlassTokens.PanelTop.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .height(82.dp)
                                    .aspectRatio(16f / 10f)
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = "${rom.name} screenshot",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Clamped Tap-to-Expand Synopsis Card
                CompanionGlassCard(
                    accentColor = romAccent,
                    borderAccentAlpha = 0.28f,
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .animateContentSize()
                        .clickable { if (!rom.summary.isNullOrBlank()) synopsisExpanded = !synopsisExpanded }
                ) {
                    CompanionSectionLabel(
                        text = stringResource(R.string.companion_cloud_synopsis),
                        accent = romAccent,
                        trailing = if (!rom.summary.isNullOrBlank()) {
                            {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (synopsisExpanded) "Tap to collapse" else "Tap to expand",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = TextSecondary
                                    )
                                    Icon(
                                        imageVector = if (synopsisExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        } else null
                    )

                    when {
                        isLoadingRomDetail && rom.summary.isNullOrBlank() -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = romAccent, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Loading RomM metadata…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        !rom.summary.isNullOrBlank() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .let { if (synopsisExpanded) it.verticalScroll(rememberScrollState()) else it }
                            ) {
                                Text(
                                    text = rom.summary,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    ),
                                    color = TextPrimary.copy(alpha = 0.90f),
                                    maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        else -> {
                            Text(
                                text = stringResource(R.string.companion_cloud_no_synopsis),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else if (highlightedPlatform != null) {
                val platform = highlightedPlatform
                val localCount = localGames.count { it.consoleSlug == platform.mappedLocalSlug }
                val totalCloud = platform.romCount.coerceAtLeast(0)
                val syncRatio = if (totalCloud > 0) {
                    (localCount.toFloat() / totalCloud.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val consoleSystem = ConsoleCatalog.getBySlug(platform.mappedLocalSlug)

                CompanionGlassCard(
                    accentColor = romAccent,
                    borderAccentAlpha = 0.40f,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompanionSectionLabel(text = "Local Sync Coverage", accent = romAccent)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = consoleSystem?.displayName ?: platform.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(syncRatio * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = CloudEmerald
                            )
                        }
                        CompanionCapsuleProgressBar(
                            progress = syncRatio,
                            accentColor = CloudEmerald,
                            height = 9.dp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompanionMetricTile(
                            label = "Local ROMs",
                            value = localCount.toString(),
                            accent = CloudEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionMetricTile(
                            label = "Cloud ROMs",
                            value = totalCloud.toString(),
                            accent = romAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = CompanionGlassTokens.SegmentedTrack.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Default.Memory, contentDescription = null, tint = romAccent, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${ConsoleCatalog.getBySlug(platform.mappedLocalSlug)?.displayName ?: platform.name} • ${ConsoleCatalog.defaultPresetForConsole(platform.mappedLocalSlug)?.displayName ?: "System Intent"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                CompanionGlassCard(
                    accentColor = CloudEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Select a RomM platform on the main screen to inspect sync coverage and ROM metadata.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
