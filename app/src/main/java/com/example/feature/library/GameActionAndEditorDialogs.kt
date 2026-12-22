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
import androidx.compose.material3.Button
import com.example.ui.components.KoreAlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CollectionEntity
import com.example.data.local.GameEntity
import com.example.feature.retroachievements.Md5VerificationUiState
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.system.PlaytimeTracker
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.consoleAccentColor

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
    onRemoveFromContinuePlaying: (() -> Unit)? = null
) {
    val system = ConsoleCatalog.getBySlug(game.consoleSlug)
    val accent = consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${system?.displayName ?: game.consoleSlug.uppercase()} • ${game.fileName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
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
                Button(
                    onClick = {
                        onDismiss()
                        onLaunch()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quick_action_play_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play Now")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_action_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (game.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            tint = if (game.isFavorite) HardcoreGold else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (game.isFavorite) "Favorited" else "Favorite", maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = onOpenMetadataEditor,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_action_edit_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Info", maxLines = 1)
                    }
                }

                if (!game.isAndroidApp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenEmulatorPicker()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_action_emulator_button")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Emulator", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onScrapeArt()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_action_scrape_button")
                        ) {
                            Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Scrape Art", maxLines = 1)
                        }
                    }
                }

                if (collections.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    Text(
                        text = "Collections",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        collections.forEach { coll ->
                            val isMember = coll.id in memberCollectionIds
                            FilterChip(
                                selected = isMember,
                                onClick = { onToggleCollection(coll.id, !isMember) },
                                label = { Text(coll.name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                if (game.lastPlayedAt != null && onRemoveFromContinuePlaying != null) {
                    OutlinedButton(
                        onClick = {
                            onRemoveFromContinuePlaying()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("quick_action_remove_continue_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Remove from Continue Playing")
                    }
                }

                OutlinedButton(
                    onClick = {
                        onToggleHidden()
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quick_action_hide_button")
                ) {
                    Icon(
                        imageVector = if (game.isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (game.isHidden) "Unhide Game" else "Hide from Library")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Close")
            }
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

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Game Metadata") },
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
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                                Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("metadata_pick_cover_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Cover Photo")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!game.isAndroidApp) {
                                OutlinedButton(
                                    onClick = onScrapeArt,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Re-Scrape", maxLines = 1)
                                }
                            }
                            TextButton(
                                onClick = {
                                    pickedCoverUri = null
                                    clearCover = true
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }

                // Favorite & Hidden switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Favorite", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hide from Library", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isHidden, onCheckedChange = { isHidden = it })
                }

                // Per-Game AYN Thor 2nd-Screen Override
                if (!game.isAndroidApp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "AYN Thor 2nd-Screen Behavior",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SecondScreenLaunchPolicy.entries.forEach { policy ->
                                FilterChip(
                                    selected = secondScreenPolicy == policy,
                                    onClick = { secondScreenPolicy = policy },
                                    label = { Text(policy.label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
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
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            collections.forEach { coll ->
                                val active = coll.id in selectedCollections
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedCollections = if (active) {
                                            selectedCollections - coll.id
                                        } else {
                                            selectedCollections + coll.id
                                        }
                                    },
                                    label = { Text(coll.name) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                // ROM MD5 Hash Verification for RetroAchievements
                if (!game.isAndroidApp) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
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
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (md5State is Md5VerificationUiState.Hashing) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (!game.romMd5Hash.isNullOrBlank()) {
                                Text(
                                    text = "Cached MD5: ${game.romMd5Hash}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                        color = if (r.matchedByHash) CloudEmerald else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = r.md5Hex.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                is Md5VerificationUiState.Error -> {
                                    Text(
                                        text = md5State.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                else -> Unit
                            }
                            OutlinedButton(
                                onClick = onVerifyMd5,
                                enabled = md5State !is Md5VerificationUiState.Hashing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("metadata_verify_md5_button")
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify ROM MD5 & Match RA")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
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
                    .height(48.dp)
                    .testTag("metadata_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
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
                Icon(Icons.Default.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Custom Collections")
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
                    FilledTonalButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreateCollection(newName, selectedAccent)
                                newName = ""
                            }
                        },
                        enabled = newName.isNotBlank(),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("create_collection_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create")
                    }
                }

                if (collections.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    collections.forEach { coll ->
                        val isRenaming = editingId == coll.id
                        val isConfirmingDelete = pendingDeleteId == coll.id
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(coll.accentColorHex).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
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
                                        TextButton(
                                            onClick = {
                                                if (renameBuffer.isNotBlank()) {
                                                    onRenameCollection(coll.id, renameBuffer)
                                                }
                                                editingId = null
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) { Text("Save") }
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
                                                Icon(Icons.Default.Edit, contentDescription = "Rename ${coll.name}", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = {
                                                pendingDeleteId = if (isConfirmingDelete) null else coll.id
                                            }) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Delete ${coll.name}",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isConfirmingDelete) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { pendingDeleteId = null },
                                            modifier = Modifier.height(48.dp)
                                        ) { Text("Cancel") }
                                        TextButton(
                                            onClick = {
                                                pendingDeleteId = null
                                                onDeleteCollection(coll.id)
                                            },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Delete", color = MaterialTheme.colorScheme.error)
                                        }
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
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Done")
            }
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
    onDismiss: () -> Unit
) {
    val system = ConsoleCatalog.getBySlug(game.consoleSlug)
    val accent = consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)
    val cover = game.boxartUrl ?: game.titleScreenUrl

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Surprise Me!")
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
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianDeck,
                    border = BorderStroke(2.dp, accent),
                    modifier = Modifier
                        .width(136.dp)
                        .aspectRatio(0.75f)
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
                            Icon(Icons.Default.Casino, contentDescription = null, tint = accent, modifier = Modifier.size(40.dp))
                        }
                    }
                }
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val playLabel = PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs).ifBlank { "Unplayed gem" }
                Text(
                    text = "${system?.displayName ?: game.consoleSlug.uppercase()} • $playLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onPlayNow()
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("surprise_me_play_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play Now")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) { Text("Close") }
                FilledTonalButton(
                    onClick = onRollAgain,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("surprise_me_roll_button")
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Roll Again")
                }
            }
        }
    )
}
