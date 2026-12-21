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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.GameEntity
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.RommPlatform
import com.example.data.remote.RommRomItem
import com.example.model.ConsoleCatalog
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.consoleAccentColor
import java.util.Locale

/**
 * Zero-redundancy Cloud Library (RomM) Companion View.
 * - Hosts the live Download Queue (removed from Primary in Dual Mode).
 * - When browsing Platforms: shows Cloud vs. Local sync coverage meter & target folder specs.
 * - When browsing ROMs: shows full-bleed blurred boxart backdrop (NO duplicate boxart card),
 *   genres/year/region chips, scrollable full synopsis, screenshot strip, and bottom thumb-zone
 *   Download pill.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CloudCompanionView(
    isRommConfigured: Boolean,
    selectedPlatform: RommPlatform?,
    highlightedPlatform: RommPlatform?,
    highlightedRom: RommRomItem?,
    isLoadingRomDetail: Boolean,
    localGames: List<GameEntity>,
    downloads: List<RommDownloadTask>,
    hapticsEnabled: Boolean,
    onOpenPlatform: (RommPlatform) -> Unit,
    onDownloadRom: (RommRomItem) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeQueue = downloads.filter {
        it.status == DownloadStatus.DOWNLOADING ||
            it.status == DownloadStatus.QUEUED ||
            it.status == DownloadStatus.FAILED
    }

    if (!isRommConfigured) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("companion_cloud_unconfigured"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = null,
                    tint = CloudEmerald,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = stringResource(R.string.cloud_not_connected_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Rich ROM metadata, synopsis, screenshots, and the live RomM download queue appear here once connected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                CompanionThumbPillButton(
                    text = stringResource(R.string.cloud_open_settings),
                    icon = Icons.Default.Settings,
                    hapticsEnabled = hapticsEnabled,
                    onClick = onNavigateToSettings,
                    containerColor = CloudEmerald,
                    modifier = Modifier.testTag("companion_cloud_open_settings")
                )
            }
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
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Live Download Queue (sole home in Dual Mode)
            if (activeQueue.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_cloud_download_queue")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = null,
                                    tint = CloudEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.cloud_queue_header),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CloudEmerald
                                )
                            }
                            Text(
                                text = "${activeQueue.size} active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        activeQueue.take(3).forEach { task ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = when (task.status) {
                                            DownloadStatus.DOWNLOADING -> "${(task.progressFraction * 100).toInt()}%"
                                            DownloadStatus.QUEUED -> "QUEUED"
                                            DownloadStatus.FAILED -> "FAILED"
                                            DownloadStatus.COMPLETED -> "DONE"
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
                                    LinearProgressIndicator(
                                        progress = { task.progressFraction },
                                        color = CloudEmerald,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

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

                // Scrollable Metadata & Synopsis Core (never repeats primary boxart card or file size)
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
                        // Release Year / Genres / Regions / Publisher Chips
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

                        // Synopsis Block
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
                                    style = MaterialTheme.typography.labelSmall,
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

                        // Screenshot Gallery Strip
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
                                            .height(82.dp)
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

                // Bottom Thumb-Zone Action Pill
                val downloadingTask = activeTask?.takeIf { isDownloading }
                when {
                    downloadingTask != null -> {
                        Surface(
                            color = CloudEmerald.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Downloading → /${rom.mappedLocalSlug}/",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CloudEmerald
                                    )
                                    Text(
                                        text = "${(downloadingTask.progressFraction * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CloudEmerald
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { downloadingTask.progressFraction },
                                    color = CloudEmerald,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    isDownloadedLocally -> {
                        Surface(
                            color = CloudEmerald.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = CloudEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ready locally in /${rom.mappedLocalSlug}/",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CloudEmerald
                                )
                            }
                        }
                    }
                    else -> {
                        CompanionThumbPillButton(
                            text = "Download to /${rom.mappedLocalSlug}/",
                            icon = Icons.Default.Download,
                            hapticsEnabled = hapticsEnabled,
                            onClick = { onDownloadRom(rom) },
                            containerColor = CloudEmerald,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("companion_cloud_download_button")
                        )
                    }
                }
            } else if (highlightedPlatform != null) {
                // Platform Grid Companion: Sync Coverage vs Local Folder (never duplicates platform card name/count alone)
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
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "LOCAL SYNC COVERAGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$localCount local / $totalCloud cloud ROMs",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${(syncRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CloudEmerald
                                )
                            }
                            LinearProgressIndicator(
                                progress = { syncRatio },
                                color = CloudEmerald,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Local destination: /${platform.mappedLocalSlug}/ • Emulator: ${ConsoleCatalog.defaultPresetForConsole(platform.mappedLocalSlug)?.displayName ?: "System Intent"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Highlight any ROM inside this platform to read its full synopsis, release regions, and screenshots here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                CompanionThumbPillButton(
                    text = "Browse ${platform.mappedLocalSlug.uppercase(Locale.US)} Cloud",
                    icon = Icons.Default.FolderOpen,
                    hapticsEnabled = hapticsEnabled,
                    onClick = { onOpenPlatform(platform) },
                    containerColor = CloudEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_cloud_browse_platform_button")
                )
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
