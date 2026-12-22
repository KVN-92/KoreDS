package com.example.feature.downloads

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.di.InlineCardFeedback
import com.example.data.local.GameEntity
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.ScrapeProgress
import com.example.data.remote.UpdateCheckState
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.PageShortcutAction
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.formatBytes
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

private class DownloadNavAction(
    val id: String,
    val onActivate: () -> Unit
)

/**
 * Dedicated Transfers & Background Jobs Hub (Page 6 — Always Visible on Top Bar).
 *
 * Manages:
 * 1. RomM Cloud ROM downloads (active progress, disk-space pre-check warnings, cancel + `.part` cleanup,
 *    retry, persistent history across restarts, clear completed with `X`, and direct `Launch`).
 * 2. Libretro Artwork Scraper jobs (live progress, `START` to Scrape Missing, Force Refresh, or Cancel).
 * 3. KoreDS App Update checks and in-app sideload APK downloads.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadsScreen(
    downloads: List<RommDownloadTask>,
    localGames: List<GameEntity>,
    scrapeProgress: ScrapeProgress,
    updateCheckState: UpdateCheckState,
    apkDownloadState: ApkUpdateDownloadState,
    inlineFeedback: Map<String, InlineCardFeedback>,
    isRommConfigured: Boolean,
    showCloudPage: Boolean,
    freeStorageBytes: Long,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    adaptiveLayout: KoreAdaptiveLayout,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    pageShortcutEvents: SharedFlow<PageShortcutAction> = remember { MutableSharedFlow() },
    quickActionBarRequestTick: Int = 0,
    onCancelDownload: (Int) -> Unit,
    onRetryDownload: (RommDownloadTask) -> Unit,
    onClearFinishedDownloads: () -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onOpenCloudPage: () -> Unit,
    onScrapeMissing: () -> Unit,
    onRescrapeAll: () -> Unit,
    onCancelScrape: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onCancelApkUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val orderedDownloads = remember(downloads) {
        downloads.asReversed()
    }
    val hasFinishedDownloads = remember(orderedDownloads) {
        orderedDownloads.any {
            it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED
        }
    }
    val activeCount = remember(orderedDownloads) {
        orderedDownloads.count {
            it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
        }
    }

    val matchedGameByRomId = remember(orderedDownloads, localGames) {
        orderedDownloads.associate { task ->
            val matched = localGames.firstOrNull { g ->
                !g.isAndroidApp &&
                    g.consoleSlug == task.consoleSlug &&
                    ( (!task.fileName.isNullOrBlank() && g.fileName.equals(task.fileName, ignoreCase = true)) ||
                        g.title.equals(task.title, ignoreCase = true) )
            }
            task.romId to matched
        }
    }

    val availableRelease = (updateCheckState as? UpdateCheckState.UpdateAvailable)?.release
    val isApkDownloading = apkDownloadState is ApkUpdateDownloadState.Downloading

    // Build deterministic controller cursor row list across Scraper, Updates, and Transfers
    val navActions = remember(
        orderedDownloads,
        matchedGameByRomId,
        hasFinishedDownloads,
        scrapeProgress.isScraping,
        availableRelease,
        isApkDownloading,
        isRommConfigured,
        showCloudPage
    ) {
        buildList {
            if (hasFinishedDownloads) {
                add(DownloadNavAction("clear_finished", onClearFinishedDownloads))
            }
            orderedDownloads.forEach { task ->
                when (task.status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        add(DownloadNavAction("task_${task.romId}") { onCancelDownload(task.romId) })
                    }
                    DownloadStatus.FAILED -> {
                        add(DownloadNavAction("task_${task.romId}") { onRetryDownload(task) })
                    }
                    DownloadStatus.COMPLETED -> {
                        val game = matchedGameByRomId[task.romId]
                        if (game != null) {
                            add(DownloadNavAction("task_${task.romId}") { onLaunchGame(game) })
                        }
                    }
                }
            }
            if (orderedDownloads.isEmpty() && showCloudPage && !isRommConfigured) {
                add(DownloadNavAction("open_cloud", onOpenCloudPage))
            }
            if (scrapeProgress.isScraping) {
                add(DownloadNavAction("scraper_primary", onCancelScrape))
            } else {
                add(DownloadNavAction("scraper_primary", onScrapeMissing))
            }
            when {
                isApkDownloading -> add(DownloadNavAction("updates_primary", onCancelApkUpdate))
                availableRelease != null -> add(DownloadNavAction("updates_primary", onOpenUpdateDialog))
                else -> add(DownloadNavAction("updates_primary", onCheckUpdates))
            }
        }
    }

    var focusedActionIdx by rememberSaveable { mutableIntStateOf(0) }
    val safeIdx = focusedActionIdx.coerceIn(0, (navActions.size - 1).coerceAtLeast(0))
    LaunchedEffect(navActions.size) {
        if (focusedActionIdx != safeIdx) focusedActionIdx = safeIdx
    }
    val focusedActionId = navActions.getOrNull(safeIdx)?.id

    // START -> Scrape Missing Artwork (or Cancel if already scraping)
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0) {
            if (scrapeProgress.isScraping) {
                onCancelScrape()
            } else {
                onScrapeMissing()
            }
        }
    }

    // X -> Clear Completed & Failed transfer history
    LaunchedEffect(pageShortcutEvents) {
        pageShortcutEvents.collect { shortcut ->
            if (shortcut == PageShortcutAction.TERTIARY_X && hasFinishedDownloads) {
                onClearFinishedDownloads()
            }
        }
    }

    val latestActions by rememberUpdatedState(navActions)
    val latestIdx by rememberUpdatedState(safeIdx)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            val actions = latestActions
            if (actions.isEmpty()) return@collect
            val cur = latestIdx.coerceIn(0, actions.lastIndex)
            when (event) {
                GridNavEvent.CONFIRM -> actions[cur].onActivate()
                GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> {
                    if (cur > 0) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedActionIdx = cur - 1
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                    if (cur < actions.lastIndex) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedActionIdx = cur + 1
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                else -> Unit
            }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            start = adaptiveLayout.screenHorizontalPadding,
            end = adaptiveLayout.screenHorizontalPadding,
            top = 10.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("downloads_screen")
    ) {
        item(key = "downloads_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Downloads & Background Jobs",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = buildString {
                            append("$activeCount active transfer(s)")
                            if (freeStorageBytes > 0L) {
                                append(" • ${formatBytes(freeStorageBytes)} free disk space")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (hasFinishedDownloads) {
                    val isClearFocused = focusedActionId == "clear_finished"
                    OutlinedButton(
                        onClick = onClearFinishedDownloads,
                        border = BorderStroke(
                            width = if (isClearFocused) 2.dp else 1.dp,
                            color = if (isClearFocused) KoreCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("downloads_clear_completed_button")
                    ) {
                        Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear History")
                    }
                }
            }
        }

        // Section 1: RomM Cloud Transfers
        item(key = "romm_section_title") {
            SectionBadgeRow(
                title = "ROMM CLOUD TRANSFERS",
                countBadge = "${orderedDownloads.size}",
                accent = CloudEmerald
            )
        }

        if (orderedDownloads.isEmpty()) {
            item(key = "romm_empty_card") {
                val isOpenCloudFocused = focusedActionId == "open_cloud"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (isOpenCloudFocused) 2.dp else 1.dp,
                        color = if (isOpenCloudFocused) CloudEmerald else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("downloads_empty_romm_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No recent ROM transfers",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Queued, active, completed, and failed RomM transfers appear here and persist across restarts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (showCloudPage && !isRommConfigured) {
                            Spacer(modifier = Modifier.width(12.dp))
                            FilledTonalButton(
                                onClick = onOpenCloudPage,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("downloads_open_cloud_button")
                            ) {
                                Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Connect Cloud")
                            }
                        }
                    }
                }
            }
        } else {
            itemsIndexed(orderedDownloads, key = { _, task -> "dl_${task.romId}" }) { _, task ->
                val isCardFocused = focusedActionId == "task_${task.romId}"
                val matchedGame = matchedGameByRomId[task.romId]
                RommTransferTaskCard(
                    task = task,
                    isFocused = isCardFocused,
                    matchedGame = matchedGame,
                    onCancel = { onCancelDownload(task.romId) },
                    onRetry = { onRetryDownload(task) },
                    onLaunch = { matchedGame?.let(onLaunchGame) }
                )
            }
        }

        // Section 2: Libretro Artwork Scraper
        item(key = "scraper_job_card") {
            val isScraperFocused = focusedActionId == "scraper_primary"
            val scraperFeedback = inlineFeedback["scraper"]

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionBadgeRow(
                    title = "LIBRETRO ARTWORK SCRAPER",
                    countBadge = if (scrapeProgress.isScraping) "ACTIVE" else "READY",
                    accent = SoftcoreSky
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (isScraperFocused) 2.dp else 1.dp,
                        color = if (isScraperFocused) SoftcoreSky else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("downloads_scraper_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = null,
                                tint = SoftcoreSky,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (scrapeProgress.isScraping) {
                                        "Scraping ${scrapeProgress.currentTitle.ifBlank { "library artwork" }}…"
                                    } else {
                                        "Boxart & Title Screen Scraper"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (scrapeProgress.isScraping) {
                                        "${scrapeProgress.completed} / ${scrapeProgress.total} checked • ${scrapeProgress.hits} covers matched"
                                    } else {
                                        "Automatically fetches cover art when Cloud ROM downloads finish, or batch-scrapes missing covers."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (scrapeProgress.isScraping) {
                            val frac = if (scrapeProgress.total > 0) {
                                (scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                color = SoftcoreSky,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (scraperFeedback != null) {
                            Text(
                                text = scraperFeedback.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (scraperFeedback.isError) MaterialTheme.colorScheme.error else CloudEmerald,
                                modifier = Modifier.testTag("downloads_scraper_inline_feedback")
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (scrapeProgress.isScraping) {
                                OutlinedButton(
                                    onClick = onCancelScrape,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("downloads_cancel_scrape_button")
                                ) {
                                    Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cancel Scrape")
                                }
                            } else {
                                Button(
                                    onClick = onScrapeMissing,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("downloads_scrape_missing_button")
                                ) {
                                    Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Scrape Missing Art")
                                }
                                OutlinedButton(
                                    onClick = onRescrapeAll,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("downloads_rescrape_all_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Force Refresh All")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: KoreDS App Updates
        item(key = "updates_job_card") {
            val isUpdatesFocused = focusedActionId == "updates_primary"
            val updatesFeedback = inlineFeedback["updates"]

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionBadgeRow(
                    title = "KOREDS APP UPDATES",
                    countBadge = "v${BuildConfig.VERSION_NAME}",
                    accent = HardcoreGold
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (isUpdatesFocused) 2.dp else 1.dp,
                        color = if (isUpdatesFocused) HardcoreGold else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("downloads_updates_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NewReleases,
                                contentDescription = null,
                                tint = if (availableRelease != null) CloudEmerald else HardcoreGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (updateCheckState) {
                                        is UpdateCheckState.Checking -> "Checking GitHub releases…"
                                        is UpdateCheckState.UpdateAvailable -> "Update Available: ${updateCheckState.release.tagName}"
                                        is UpdateCheckState.UpToDate -> "KoreDS is up to date (${updateCheckState.latestTag})"
                                        is UpdateCheckState.Error -> "Update check failed"
                                        UpdateCheckState.Idle -> "Installed build v${BuildConfig.VERSION_NAME}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = when (apkDownloadState) {
                                        is ApkUpdateDownloadState.Downloading ->
                                            "Downloading ${apkDownloadState.tagName} (${formatBytes(apkDownloadState.downloadedBytes)} / ${formatBytes(apkDownloadState.totalBytes)})"
                                        is ApkUpdateDownloadState.ReadyToInstall ->
                                            "Update ${apkDownloadState.tagName} downloaded and ready to install."
                                        is ApkUpdateDownloadState.Error -> apkDownloadState.message
                                        ApkUpdateDownloadState.Idle ->
                                            (updateCheckState as? UpdateCheckState.Error)?.message
                                                ?: "Check GitHub releases and download signed APK updates directly."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (apkDownloadState is ApkUpdateDownloadState.Error || updateCheckState is UpdateCheckState.Error) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        if (apkDownloadState is ApkUpdateDownloadState.Downloading) {
                            LinearProgressIndicator(
                                progress = { apkDownloadState.progressFraction },
                                color = CloudEmerald,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (updatesFeedback != null) {
                            Text(
                                text = updatesFeedback.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (updatesFeedback.isError) MaterialTheme.colorScheme.error else CloudEmerald
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when {
                                apkDownloadState is ApkUpdateDownloadState.Downloading -> {
                                    OutlinedButton(
                                        onClick = onCancelApkUpdate,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("downloads_cancel_apk_button")
                                    ) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cancel Download")
                                    }
                                }
                                availableRelease != null -> {
                                    Button(
                                        onClick = onOpenUpdateDialog,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("downloads_view_update_button")
                                    ) {
                                        Icon(Icons.Default.NewReleases, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (apkDownloadState is ApkUpdateDownloadState.ReadyToInstall) {
                                                "Install ${availableRelease.tagName}"
                                            } else {
                                                "Download ${availableRelease.tagName}"
                                            }
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onCheckUpdates,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("downloads_check_updates_button")
                                    ) {
                                        Text("Re-check")
                                    }
                                }
                                else -> {
                                    FilledTonalButton(
                                        onClick = onCheckUpdates,
                                        enabled = updateCheckState !is UpdateCheckState.Checking,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("downloads_check_updates_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Check for Updates")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionBadgeRow(
    title: String,
    countBadge: String,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Surface(
            color = accent.copy(alpha = 0.16f),
            shape = CircleShape,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Text(
                text = countBadge,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RommTransferTaskCard(
    task: RommDownloadTask,
    isFocused: Boolean,
    matchedGame: GameEntity?,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onLaunch: () -> Unit
) {
    val statusAccent = when (task.status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> KoreCyan
        DownloadStatus.COMPLETED -> CloudEmerald
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) statusAccent else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("download_task_card_${task.romId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when (task.status) {
                            DownloadStatus.COMPLETED -> Icons.Default.CheckCircle
                            DownloadStatus.FAILED -> Icons.Default.ErrorOutline
                            else -> Icons.Default.CloudDownload
                        },
                        contentDescription = null,
                        tint = statusAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "/${task.consoleSlug.uppercase(Locale.US)}/ • " + when (task.status) {
                                DownloadStatus.QUEUED -> "Queued"
                                DownloadStatus.DOWNLOADING ->
                                    "${formatBytes(task.downloadedBytes)} / ${formatBytes(task.totalBytes)}"
                                DownloadStatus.COMPLETED ->
                                    if (task.totalBytes > 0L) "Completed (${formatBytes(task.totalBytes)})" else "Completed"
                                DownloadStatus.FAILED -> "Transfer failed"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (task.status) {
                        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                            OutlinedButton(
                                onClick = onCancel,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("downloads_cancel_${task.romId}")
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Cancel")
                            }
                        }
                        DownloadStatus.FAILED -> {
                            FilledTonalButton(
                                onClick = onRetry,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("downloads_retry_${task.romId}")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Retry")
                            }
                            OutlinedButton(
                                onClick = onCancel,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("downloads_dismiss_${task.romId}")
                            ) {
                                Text("Dismiss")
                            }
                        }
                        DownloadStatus.COMPLETED -> {
                            if (matchedGame != null) {
                                Button(
                                    onClick = onLaunch,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("downloads_launch_${task.romId}")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Launch")
                                }
                            }
                        }
                    }
                }
            }

            if (task.status == DownloadStatus.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { task.progressFraction },
                    color = KoreCyan,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!task.errorMessage.isNullOrBlank()) {
                Text(
                    text = task.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("downloads_error_${task.romId}")
                )
            }
        }
    }
}
