package com.example.feature.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CollectionEntity
import com.example.data.local.GameEntity
import com.example.feature.retroachievements.Md5VerificationUiState
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.settings.SettingsOptionPill
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.system.PlaytimeTracker
import com.example.ui.components.KoreAlertDialog
import com.example.ui.components.KoreConsolePill
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Controller-friendly Quick Game Action Sheet (opened with X on a focused game poster).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickGameActionSheetDialog(
    game: GameEntity,
    collections: List<CollectionEntity>,
    memberCollectionIds: Set<String>,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMetadataEditor: () -> Unit,
    onOpenEmulatorPicker: () -> Unit,
    onToggleCollection: (String, Boolean) -> Unit,
    onScrapeArt: () -> Unit,
    onToggleHidden: () -> Unit,
    onDismiss: () -> Unit,
    onRemoveFromContinuePlaying: (() -> Unit)? = null,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() }
) {
    val system = ConsoleCatalog.getBySlug(game.consoleSlug)
    val osAccent = LocalKoreOsTheme.current.accent
    val consoleAccent = consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)

    val rows = remember(game.id, game.isAndroidApp, collections, game.lastPlayedAt, onRemoveFromContinuePlaying != null) {
        buildList<List<String>> {
            add(listOf("play"))
            add(listOf("favorite", "edit"))
            if (!game.isAndroidApp) {
                add(listOf("emulator", "scrape"))
            }
            if (collections.isNotEmpty()) {
                collections.chunked(2).forEach { chunk ->
                    add(chunk.map { "coll:${it.id}" })
                }
            }
            if (game.lastPlayedAt != null && onRemoveFromContinuePlaying != null) {
                add(listOf("remove_continue"))
            }
            add(listOf("hide"))
            add(listOf("close"))
        }
    }
    var focusedRow by remember(game.id) { mutableIntStateOf(0) }
    var focusedCol by remember(game.id) { mutableIntStateOf(0) }
    val safeRow = focusedRow.coerceIn(0, (rows.size - 1).coerceAtLeast(0))
    val safeCol = focusedCol.coerceIn(0, ((rows.getOrNull(safeRow)?.size ?: 1) - 1).coerceAtLeast(0))
    val focusedId = rows.getOrNull(safeRow)?.getOrNull(safeCol)

    val latestRows by rememberUpdatedState(rows)
    val latestRow by rememberUpdatedState(safeRow)
    val latestCol by rememberUpdatedState(safeCol)
    val latestGame by rememberUpdatedState(game)
    val latestMembers by rememberUpdatedState(memberCollectionIds)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            val currentRows = latestRows
            if (currentRows.isEmpty()) return@collect
            when (event) {
                GridNavEvent.MOVE_UP -> {
                    val nextRow = (latestRow - 1).coerceAtLeast(0)
                    focusedRow = nextRow
                    focusedCol = latestCol.coerceIn(0, currentRows[nextRow].lastIndex)
                }
                GridNavEvent.MOVE_DOWN -> {
                    val nextRow = (latestRow + 1).coerceAtMost(currentRows.lastIndex)
                    focusedRow = nextRow
                    focusedCol = latestCol.coerceIn(0, currentRows[nextRow].lastIndex)
                }
                GridNavEvent.MOVE_LEFT -> {
                    focusedCol = (latestCol - 1).coerceAtLeast(0)
                }
                GridNavEvent.MOVE_RIGHT -> {
                    focusedCol = (latestCol + 1).coerceAtMost(currentRows[latestRow].lastIndex)
                }
                GridNavEvent.CONFIRM -> {
                    val id = currentRows.getOrNull(latestRow)?.getOrNull(latestCol) ?: return@collect
                    when {
                        id == "play" -> {
                            onDismiss()
                            onLaunch()
                        }
                        id == "favorite" -> onToggleFavorite()
                        id == "edit" -> onOpenMetadataEditor()
                        id == "emulator" -> {
                            onDismiss()
                            onOpenEmulatorPicker()
                        }
                        id == "scrape" -> {
                            onDismiss()
                            onScrapeArt()
                        }
                        id.startsWith("coll:") -> {
                            val collId = id.removePrefix("coll:")
                            onToggleCollection(collId, collId !in latestMembers)
                        }
                        id == "remove_continue" -> {
                            onRemoveFromContinuePlaying?.invoke()
                            onDismiss()
                        }
                        id == "hide" -> {
                            onToggleHidden()
                            onDismiss()
                        }
                        id == "close" -> onDismiss()
                    }
                }
                else -> Unit
            }
        }
    }

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${system?.displayName ?: game.consoleSlug.uppercase()} • ${game.fileName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = consoleAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("quick_game_action_sheet"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    label = "Play Now",
                    icon = Icons.Default.PlayArrow,
                    style = SettingsActionButtonStyle.PRIMARY,
                    isSubFocused = focusedId == "play",
                    accentColor = osAccent,
                    onClick = {
                        onDismiss()
                        onLaunch()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("quick_action_play_button")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsActionButton(
                        label = if (game.isFavorite) "Favorited" else "Favorite",
                        icon = if (game.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = focusedId == "favorite",
                        accentColor = if (game.isFavorite) HardcoreGold else osAccent,
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("quick_action_favorite_button")
                    )

                    SettingsActionButton(
                        label = "Edit Info",
                        icon = Icons.Default.Edit,
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = focusedId == "edit",
                        accentColor = osAccent,
                        onClick = onOpenMetadataEditor,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("quick_action_edit_button")
                    )
                }

                if (!game.isAndroidApp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SettingsActionButton(
                            label = "Emulator",
                            icon = Icons.Default.Tune,
                            style = SettingsActionButtonStyle.SECONDARY,
                            isSubFocused = focusedId == "emulator",
                            accentColor = osAccent,
                            onClick = {
                                onDismiss()
                                onOpenEmulatorPicker()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("quick_action_emulator_button")
                        )

                        SettingsActionButton(
                            label = "Scrape Art",
                            icon = Icons.Default.ImageSearch,
                            style = SettingsActionButtonStyle.SECONDARY,
                            isSubFocused = focusedId == "scrape",
                            accentColor = osAccent,
                            onClick = {
                                onDismiss()
                                onScrapeArt()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("quick_action_scrape_button")
                        )
                    }
                }

                if (collections.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Text(
                        text = "Collections",
                        style = MaterialTheme.typography.labelMedium,
                        color = osAccent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        collections.forEach { coll ->
                            val isMember = coll.id in memberCollectionIds
                            SettingsOptionPill(
                                label = coll.name,
                                selected = isMember,
                                isSubFocused = focusedId == "coll:${coll.id}",
                                accentColor = osAccent,
                                onClick = { onToggleCollection(coll.id, !isMember) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                if (game.lastPlayedAt != null && onRemoveFromContinuePlaying != null) {
                    SettingsActionButton(
                        label = "Remove from Continue Playing",
                        icon = Icons.Default.History,
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = focusedId == "remove_continue",
                        accentColor = osAccent,
                        onClick = {
                            onRemoveFromContinuePlaying()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("quick_action_remove_continue_button")
                    )
                }

                SettingsActionButton(
                    label = if (game.isHidden) "Unhide Game" else "Hide from Library",
                    icon = if (game.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = focusedId == "hide",
                    accentColor = osAccent,
                    onClick = {
                        onToggleHidden()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("quick_action_hide_button")
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            KoreConsolePill(
                label = "Close",
                selected = focusedId == "close",
                accentColor = osAccent,
                onClick = onDismiss,
                height = 36.dp
            )
        }
    )
}

/**
 * Full Per-Game Metadata Editor with custom title, custom box art Photo Picker, Favorite/Hidden toggles,
 * Custom Collections membership, AYN Thor per-game 2nd-screen policy, and header-aware ROM MD5 verification.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerGameMetadataEditorDialog(
    game: GameEntity,
    collections: List<CollectionEntity>,
    initialCollectionIds: Set<String>,
    md5State: Md5VerificationUiState,
    isRaConfigured: Boolean,
    maxContentHeight: Dp,
    onVerifyMd5: () -> Unit,
    onScrapeArt: () -> Unit,
    onSave: (
        customTitle: String?,
        customCoverUri: String?,
        clearCustomCover: Boolean,
        isFavorite: Boolean,
        isHidden: Boolean,
        secondScreenPolicy: SecondScreenLaunchPolicy,
        selectedCollectionIds: Set<String>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var titleInput by remember(game.id) { mutableStateOf(game.displayTitle) }
    var isFavorite by remember(game.id) { mutableStateOf(game.isFavorite) }
    var isHidden by remember(game.id) { mutableStateOf(game.isHidden) }
    var secondScreenPolicy by remember(game.id) {
        mutableStateOf(SecondScreenLaunchPolicy.fromStorageKey(game.secondScreenMode))
    }
    var selectedCollections by remember(game.id, initialCollectionIds) {
        mutableStateOf(initialCollectionIds)
    }
    var pickedCoverUri by remember(game.id) { mutableStateOf<String?>(null) }
    var clearCover by remember(game.id) { mutableStateOf(false) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedCoverUri = uri.toString()
            clearCover = false
        }
    }

    val osAccent = LocalKoreOsTheme.current.accent

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Game Metadata",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxContentHeight)
                    .verticalScroll(rememberScrollState())
                    .testTag("game_metadata_editor_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Display Title") },
                    supportingText = { Text("Original ROM: ${game.fileName}", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("metadata_title_input")
                )

                // Cover Art Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val previewModel = when {
                        clearCover -> null
                        !pickedCoverUri.isNullOrBlank() -> pickedCoverUri
                        else -> game.boxartUrl ?: game.titleScreenUrl
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianDeck,
                        border = BorderStroke(1.dp, osAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .width(64.dp)
                            .aspectRatio(0.75f)
                    ) {
                        if (!previewModel.isNullOrBlank()) {
                            AsyncImage(
                                model = previewModel,
                                contentDescription = game.displayTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Default.Image, contentDescription = null, tint = TextSecondary)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SettingsActionButton(
                            label = "Pick Cover Photo",
                            icon = Icons.Default.Image,
                            style = SettingsActionButtonStyle.SECONDARY,
                            accentColor = osAccent,
                            onClick = {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("metadata_pick_cover_button")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!game.isAndroidApp) {
                                SettingsActionButton(
                                    label = "Re-Scrape",
                                    style = SettingsActionButtonStyle.SECONDARY,
                                    accentColor = osAccent,
                                    onClick = onScrapeArt,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                )
                            }
                            KoreConsolePill(
                                label = "Clear",
                                accentColor = osAccent,
                                onClick = {
                                    pickedCoverUri = null
                                    clearCover = true
                                },
                                height = 34.dp
                            )
                        }
                    }
                }

                // Favorite & Hidden switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Favorite", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = isFavorite,
                        onCheckedChange = { isFavorite = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianDeck,
                            checkedTrackColor = HardcoreGold
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hide from Library", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(
                        checked = isHidden,
                        onCheckedChange = { isHidden = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianDeck,
                            checkedTrackColor = osAccent
                        )
                    )
                }

                // Per-Game AYN Thor 2nd-Screen Override
                if (!game.isAndroidApp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "AYN Thor 2nd-Screen Behavior",
                            style = MaterialTheme.typography.labelMedium,
                            color = osAccent
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SecondScreenLaunchPolicy.entries.forEach { policy ->
                                SettingsOptionPill(
                                    label = policy.label,
                                    selected = secondScreenPolicy == policy,
                                    accentColor = osAccent,
                                    onClick = { secondScreenPolicy = policy }
                                )
                            }
                        }
                    }
                }

                // Collections
                if (collections.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Custom Collections",
                            style = MaterialTheme.typography.labelMedium,
                            color = osAccent
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            collections.forEach { coll ->
                                val active = coll.id in selectedCollections
                                SettingsOptionPill(
                                    label = coll.name,
                                    selected = active,
                                    accentColor = osAccent,
                                    onClick = {
                                        selectedCollections = if (active) {
                                            selectedCollections - coll.id
                                        } else {
                                            selectedCollections + coll.id
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // ROM MD5 Hash Verification for RetroAchievements
                if (!game.isAndroidApp) {
                    val md5Shape = RoundedCornerShape(12.dp)
                    Surface(
                        color = Color.Transparent,
                        shape = md5Shape,
                        border = BorderStroke(1.dp, osAccent.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(md5Shape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        KoreConsoleTokens.GlassTop.copy(alpha = 0.85f),
                                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ROM MD5 & RetroAchievements",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = osAccent
                                )
                                if (md5State is Md5VerificationUiState.Hashing) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = osAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (!game.romMd5Hash.isNullOrBlank()) {
                                Text(
                                    text = "Cached MD5: ${game.romMd5Hash}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            when (md5State) {
                                is Md5VerificationUiState.Done -> {
                                    val r = md5State.result
                                    val statusLine = when {
                                        r.matchedByHash && r.matchedTitle != null ->
                                            "Exact Hash Match: ${r.matchedTitle} (#${r.matchedRaGameId})"
                                        r.matchedTitle != null ->
                                            "Title Fallback Match: ${r.matchedTitle} (#${r.matchedRaGameId})"
                                        !isRaConfigured ->
                                            "MD5 computed (${r.methodNote}). Sign in to RetroAchievements to match."
                                        else ->
                                            "MD5 computed (${r.methodNote}) — no RA set matched."
                                    }
                                    Text(
                                        text = statusLine,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (r.matchedByHash) CloudEmerald else TextPrimary
                                    )
                                    Text(
                                        text = r.md5Hex.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                is Md5VerificationUiState.Error -> {
                                    Text(
                                        text = md5State.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AlertCrimson
                                    )
                                }
                                else -> Unit
                            }
                            SettingsActionButton(
                                label = "Verify ROM MD5 & Match RA",
                                icon = Icons.Default.Fingerprint,
                                style = SettingsActionButtonStyle.SECONDARY,
                                enabled = md5State !is Md5VerificationUiState.Hashing,
                                accentColor = osAccent,
                                onClick = onVerifyMd5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .testTag("metadata_verify_md5_button")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            SettingsActionButton(
                label = "Save",
                style = SettingsActionButtonStyle.PRIMARY,
                accentColor = osAccent,
                onClick = {
                    onSave(
                        titleInput,
                        pickedCoverUri,
                        clearCover,
                        isFavorite,
                        isHidden,
                        secondScreenPolicy,
                        selectedCollections
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .height(40.dp)
                    .testTag("metadata_save_button")
            )
        },
        dismissButton = {
            KoreConsolePill(
                label = "Cancel",
                accentColor = osAccent,
                onClick = onDismiss,
                height = 36.dp
            )
        }
    )
}

/**
 * Custom Collections Manager Dialog (create, rename, and delete user collections).
 */
@Composable
fun CollectionsManagerDialog(
    collections: List<CollectionEntity>,
    onCreateCollection: (String, Long) -> Unit,
    onRenameCollection: (String, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val osAccent = LocalKoreOsTheme.current.accent
    val accentSwatches = listOf(
        0xFF00E5FFL,
        0xFF34D399L,
        0xFFF59E0BL,
        0xFFA78BFAL,
        0xFFF43F5EL
    )
    var newName by remember { mutableStateOf("") }
    var selectedAccent by remember { mutableLongStateOf(accentSwatches.first()) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var renameBuffer by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CollectionsBookmark, contentDescription = null, tint = osAccent)
                Text(
                    text = "Custom Collections",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("collections_manager_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New collection name") },
                    placeholder = { Text("e.g. Weekend RPGs, Co-Op, Shmups") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_collection_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        accentSwatches.forEach { hex ->
                            Surface(
                                onClick = { selectedAccent = hex },
                                shape = CircleShape,
                                color = Color(hex),
                                border = BorderStroke(
                                    width = if (selectedAccent == hex) 3.dp else 1.dp,
                                    color = if (selectedAccent == hex) Color.White else Color.Transparent
                                ),
                                modifier = Modifier.size(30.dp)
                            ) {}
                        }
                    }
                    SettingsActionButton(
                        label = "Create",
                        icon = Icons.Default.Add,
                        style = SettingsActionButtonStyle.PRIMARY,
                        enabled = newName.isNotBlank(),
                        accentColor = osAccent,
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreateCollection(newName, selectedAccent)
                                newName = ""
                            }
                        },
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("create_collection_button")
                    )
                }

                if (collections.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    collections.forEach { coll ->
                        val isRenaming = editingId == coll.id
                        val isConfirmingDelete = pendingDeleteId == coll.id
                        val rowShape = RoundedCornerShape(12.dp)
                        Surface(
                            color = Color.Transparent,
                            shape = rowShape,
                            border = BorderStroke(1.dp, Color(coll.accentColorHex).copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            KoreConsoleTokens.GlassTop.copy(alpha = 0.85f),
                                            KoreConsoleTokens.GlassBottom.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                if (isRenaming) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = renameBuffer,
                                            onValueChange = { renameBuffer = it },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        KoreConsolePill(
                                            label = "Save",
                                            selected = true,
                                            accentColor = osAccent,
                                            onClick = {
                                                if (renameBuffer.isNotBlank()) {
                                                    onRenameCollection(coll.id, renameBuffer)
                                                }
                                                editingId = null
                                            },
                                            height = 36.dp
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(coll.accentColorHex))
                                            )
                                            Text(
                                                text = coll.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                editingId = coll.id
                                                renameBuffer = coll.name
                                                pendingDeleteId = null
                                            }) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Rename ${coll.name}",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = {
                                                pendingDeleteId = if (isConfirmingDelete) null else coll.id
                                            }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete ${coll.name}",
                                                    tint = AlertCrimson,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isConfirmingDelete) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                                    ) {
                                        KoreConsolePill(
                                            label = "Cancel",
                                            accentColor = osAccent,
                                            onClick = { pendingDeleteId = null },
                                            height = 34.dp
                                        )
                                        KoreConsolePill(
                                            label = "Delete",
                                            accentColor = AlertCrimson,
                                            selected = true,
                                            onClick = {
                                                pendingDeleteId = null
                                                onDeleteCollection(coll.id)
                                            },
                                            height = 34.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            KoreConsolePill(
                label = "Done",
                selected = true,
                accentColor = osAccent,
                onClick = onDismiss,
                height = 36.dp
            )
        }
    )
}

/**
 * Handheld QoL "Surprise Me" random game picker modal.
 */
@Composable
fun SurpriseMeDialog(
    game: GameEntity,
    onPlayNow: () -> Unit,
    onRollAgain: () -> Unit,
    onDismiss: () -> Unit,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() }
) {
    val system = ConsoleCatalog.getBySlug(game.consoleSlug)
    val osAccent = LocalKoreOsTheme.current.accent
    val consoleAccent = consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)
    val cover = game.boxartUrl ?: game.titleScreenUrl

    // 0 = Close, 1 = Roll Again, 2 = Play Now
    var focusedIdx by remember(game.id) { mutableIntStateOf(2) }
    val latestIdx by rememberUpdatedState(focusedIdx)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            when (event) {
                GridNavEvent.MOVE_LEFT -> focusedIdx = (latestIdx - 1).coerceAtLeast(0)
                GridNavEvent.MOVE_RIGHT -> focusedIdx = (latestIdx + 1).coerceAtMost(2)
                GridNavEvent.CONFIRM -> {
                    when (latestIdx) {
                        0 -> onDismiss()
                        1 -> onRollAgain()
                        else -> {
                            onDismiss()
                            onPlayNow()
                        }
                    }
                }
                else -> Unit
            }
        }
    }

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, tint = osAccent)
                Text(
                    text = "Surprise Me!",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("surprise_me_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .aspectRatio(0.75f)
                        .koreConsoleFocusHalo(
                            focused = true,
                            shape = RoundedCornerShape(14.dp),
                            accentColor = consoleAccent,
                            borderWidth = 2.dp,
                            focusedScale = 1.0f,
                            enableShimmer = true
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianDeck)
                ) {
                    if (!cover.isNullOrBlank()) {
                        AsyncImage(
                            model = cover,
                            contentDescription = game.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Default.Casino, contentDescription = null, tint = consoleAccent, modifier = Modifier.size(40.dp))
                        }
                    }
                }
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val playLabel = PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs).ifBlank { "Unplayed gem" }
                Text(
                    text = "${system?.displayName ?: game.consoleSlug.uppercase()} • $playLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = consoleAccent
                )
            }
        },
        confirmButton = {
            SettingsActionButton(
                label = "Play Now",
                icon = Icons.Default.PlayArrow,
                style = SettingsActionButtonStyle.PRIMARY,
                isSubFocused = focusedIdx == 2,
                accentColor = osAccent,
                onClick = {
                    onDismiss()
                    onPlayNow()
                },
                modifier = Modifier
                    .height(40.dp)
                    .testTag("surprise_me_play_button")
            )
        },
        dismissButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KoreConsolePill(
                    label = "Close",
                    selected = focusedIdx == 0,
                    accentColor = osAccent,
                    onClick = onDismiss,
                    height = 36.dp
                )
                SettingsActionButton(
                    label = "Roll Again",
                    icon = Icons.Default.Casino,
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = focusedIdx == 1,
                    accentColor = osAccent,
                    onClick = onRollAgain,
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("surprise_me_roll_button")
                )
            }
        }
    )
}
