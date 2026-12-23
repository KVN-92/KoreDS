package com.example.feature.downloads

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.PageShortcutAction
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.KoreConsolePill
import com.example.ui.components.KoreConsoleProgressBar
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.formatBytes
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import java.util.Locale

private class DownloadNavAction(
    val id: String,
    val onActivate: () -> Unit
)

private class DownloadNavRow(
    val rowId: String,
    val lazyIndex: Int,
    val actions: List<DownloadNavAction>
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
    val osAccent = LocalKoreOsTheme.current.accent
    val scope = rememberCoroutineScope()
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
                    ((!task.fileName.isNullOrBlank() && g.fileName.equals(task.fileName, ignoreCase = true)) ||
                        g.title.equals(task.title, ignoreCase = true))
            }
            task.romId to matched
        }
    }

    val availableRelease = (updateCheckState as? UpdateCheckState.UpdateAvailable)?.release
    val isApkDownloading = apkDownloadState is ApkUpdateDownloadState.Downloading

    // Build deterministic 2D row/sub-column cursor list across Header, Transfers, Scraper, and Updates
    val navRows = remember(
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
                add(
                    DownloadNavRow(
                        rowId = "clear_finished",
                        lazyIndex = 0,
                        actions = listOf(DownloadNavAction("clear_finished", onClearFinishedDownloads))
                    )
                )
            }
            if (orderedDownloads.isEmpty()) {
                if (showCloudPage && !isRommConfigured) {
                    add(
                        DownloadNavRow(
                            rowId = "open_cloud",
                            lazyIndex = 2,
                            actions = listOf(DownloadNavAction("open_cloud", onOpenCloudPage))
                        )
                    )
                }
            } else {
                orderedDownloads.forEachIndexed { idx, task ->
                    val itemLazyIdx = 2 + idx
                    when (task.status) {
                        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                            add(
                                DownloadNavRow(
                                    rowId = "task_${task.romId}",
                                    lazyIndex = itemLazyIdx,
                                    actions = listOf(
                                        DownloadNavAction("cancel_${task.romId}") { onCancelDownload(task.romId) }
                                    )
                                )
                            )
                        }
                        DownloadStatus.FAILED -> {
                            add(
                                DownloadNavRow(
                                    rowId = "task_${task.romId}",
                                    lazyIndex = itemLazyIdx,
                                    actions = listOf(
                                        DownloadNavAction("retry_${task.romId}") { onRetryDownload(task) },
                                        DownloadNavAction("dismiss_${task.romId}") { onCancelDownload(task.romId) }
                                    )
                                )
                            )
                        }
                        DownloadStatus.COMPLETED -> {
                            val game = matchedGameByRomId[task.romId]
                            if (game != null) {
                                add(
                                    DownloadNavRow(
                                        rowId = "task_${task.romId}",
                                        lazyIndex = itemLazyIdx,
                                        actions = listOf(
                                            DownloadNavAction("launch_${task.romId}") { onLaunchGame(game) }
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }
            val scraperLazyIdx = 2 + orderedDownloads.size.coerceAtLeast(1)
            add(
                DownloadNavRow(
                    rowId = "scraper",
                    lazyIndex = scraperLazyIdx,
                    actions = if (scrapeProgress.isScraping) {
                        listOf(DownloadNavAction("scraper_cancel", onCancelScrape))
                    } else {
                        listOf(
                            DownloadNavAction("scraper_missing", onScrapeMissing),
                            DownloadNavAction("scraper_rescrape", onRescrapeAll)
                        )
                    }
                )
            )
            add(
                DownloadNavRow(
                    rowId = "updates",
                    lazyIndex = scraperLazyIdx + 1,
                    actions = when {
                        isApkDownloading -> listOf(DownloadNavAction("updates_cancel", onCancelApkUpdate))
                        availableRelease != null -> listOf(
                            DownloadNavAction("updates_view", onOpenUpdateDialog),
                            DownloadNavAction("updates_recheck", onCheckUpdates)
                        )
                        else -> listOf(DownloadNavAction("updates_check", onCheckUpdates))
                    }
                )
            )
        }
    }

    var focusedRowIdx by rememberSaveable { mutableIntStateOf(0) }
    var focusedSubCol by rememberSaveable { mutableIntStateOf(0) }
    val safeRowIdx = focusedRowIdx.coerceIn(0, (navRows.size - 1).coerceAtLeast(0))
    val activeRow = navRows.getOrNull(safeRowIdx)
    val safeSubCol = focusedSubCol.coerceIn(0, ((activeRow?.actions?.size ?: 1) - 1).coerceAtLeast(0))
    LaunchedEffect(navRows.size) {
        if (focusedRowIdx != safeRowIdx) {
            focusedRowIdx = safeRowIdx
            focusedSubCol = 0
        }
    }
    val focusedRowId = activeRow?.rowId
    val focusedActionId = activeRow?.actions?.getOrNull(safeSubCol)?.id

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

    val latestRows by rememberUpdatedState(navRows)
    val latestRowIdx by rememberUpdatedState(safeRowIdx)
    val latestSubCol by rememberUpdatedState(safeSubCol)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            val rows = latestRows
            if (rows.isEmpty()) return@collect
            val rIdx = latestRowIdx.coerceIn(0, rows.lastIndex)
            val row = rows[rIdx]
            val cIdx = latestSubCol.coerceIn(0, row.actions.lastIndex)
            when (event) {
                GridNavEvent.CONFIRM -> row.actions[cIdx].onActivate()
                GridNavEvent.MOVE_LEFT -> {
                    if (cIdx > 0) {
                        focusedSubCol = cIdx - 1
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                    }
                }
                GridNavEvent.MOVE_RIGHT -> {
                    if (cIdx < row.actions.lastIndex) {
                        focusedSubCol = cIdx + 1
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                    }
                }
                GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> {
                    if (rIdx > 0) {
                        val nextRow = rows[rIdx - 1]
                        focusedRowIdx = rIdx - 1
                        focusedSubCol = cIdx.coerceIn(0, nextRow.actions.lastIndex)
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        scope.launch { runCatching { listState.animateScrollToItem(nextRow.lazyIndex) } }
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                    if (rIdx < rows.lastIndex) {
                        val nextRow = rows[rIdx + 1]
                        focusedRowIdx = rIdx + 1
                        focusedSubCol = cIdx.coerceIn(0, nextRow.actions.lastIndex)
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        scope.launch { runCatching { listState.animateScrollToItem(nextRow.lazyIndex) } }
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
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
            val headerShape = RoundedCornerShape(14.dp)
            Surface(
                shape = headerShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
                                KoreConsoleTokens.GlassBottom.copy(alpha = 0.88f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Downloads & Background Jobs",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = buildString {
                                append("$activeCount active transfer(s)")
                                if (freeStorageBytes > 0L) {
                                    append(" • ${formatBytes(freeStorageBytes)} free")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }

                    if (hasFinishedDownloads) {
                        KoreConsolePill(
                            label = "Clear History",
                            icon = Icons.Default.ClearAll,
                            selected = focusedActionId == "clear_finished",
                            accentColor = osAccent,
                            onClick = onClearFinishedDownloads,
                            height = 34.dp,
                            modifier = Modifier.testTag("downloads_clear_completed_button")
                        )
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
                val cardShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = cardShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (isOpenCloudFocused) 1.8.dp else 1.dp,
                        color = if (isOpenCloudFocused) osAccent else Color.White.copy(alpha = 0.10f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
                                    KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f)
                                )
                            )
                        )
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
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Queued, active, completed, and failed RomM transfers appear here and persist across restarts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (showCloudPage && !isRommConfigured) {
                            Spacer(modifier = Modifier.width(12.dp))
                            SettingsActionButton(
                                label = "Connect Cloud",
                                icon = Icons.Default.Cloud,
                                style = SettingsActionButtonStyle.PRIMARY,
                                isSubFocused = isOpenCloudFocused,
                                accentColor = CloudEmerald,
                                onClick = onOpenCloudPage,
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("downloads_open_cloud_button")
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(orderedDownloads, key = { _, task -> "dl_${task.romId}" }) { _, task ->
                val isCardFocused = focusedRowId == "task_${task.romId}"
                val matchedGame = matchedGameByRomId[task.romId]
                RommTransferTaskCard(
                    task = task,
                    isFocused = isCardFocused,
                    focusedActionId = focusedActionId,
                    matchedGame = matchedGame,
                    onCancel = { onCancelDownload(task.romId) },
                    onRetry = { onRetryDownload(task) },
                    onLaunch = { matchedGame?.let(onLaunchGame) }
                )
            }
        }

        // Section 2: Libretro Artwork Scraper
        item(key = "scraper_job_card") {
            val isScraperFocused = focusedRowId == "scraper"
            val scraperFeedback = inlineFeedback["scraper"]
            val cardShape = RoundedCornerShape(14.dp)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionBadgeRow(
                    title = "LIBRETRO ARTWORK SCRAPER",
                    countBadge = if (scrapeProgress.isScraping) "ACTIVE" else "READY",
                    accent = SoftcoreSky
                )
                Surface(
                    shape = cardShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (isScraperFocused) 1.6.dp else 1.dp,
                        color = if (isScraperFocused) osAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
                                    KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f)
                                )
                            )
                        )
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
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
                                    color = TextSecondary
                                )
                            }
                        }

                        if (scrapeProgress.isScraping) {
                            val frac = if (scrapeProgress.total > 0) {
                                (scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            KoreConsoleProgressBar(
                                progress = frac,
                                accentColor = SoftcoreSky,
                                height = 6.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (scraperFeedback != null) {
                            Text(
                                text = scraperFeedback.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (scraperFeedback.isError) AlertCrimson else CloudEmerald,
                                modifier = Modifier.testTag("downloads_scraper_inline_feedback")
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (scrapeProgress.isScraping) {
                                SettingsActionButton(
                                    label = "Cancel Scrape",
                                    icon = Icons.Default.Cancel,
                                    style = SettingsActionButtonStyle.DANGER,
                                    isSubFocused = focusedActionId == "scraper_cancel",
                                    accentColor = osAccent,
                                    onClick = onCancelScrape,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("downloads_cancel_scrape_button")
                                )
                            } else {
                                SettingsActionButton(
                                    label = "Scrape Missing Art",
                                    icon = Icons.Default.ImageSearch,
                                    style = SettingsActionButtonStyle.PRIMARY,
                                    isSubFocused = focusedActionId == "scraper_missing",
                                    accentColor = osAccent,
                                    onClick = onScrapeMissing,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("downloads_scrape_missing_button")
                                )
                                SettingsActionButton(
                                    label = "Force Refresh All",
                                    icon = Icons.Default.Refresh,
                                    style = SettingsActionButtonStyle.SECONDARY,
                                    isSubFocused = focusedActionId == "scraper_rescrape",
                                    accentColor = osAccent,
                                    onClick = onRescrapeAll,
                                    modifier = Modifier
                                        .height(40.dp)
                                        .testTag("downloads_rescrape_all_button")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: KoreDS App Updates
        item(key = "updates_job_card") {
            val isUpdatesFocused = focusedRowId == "updates"
            val updatesFeedback = inlineFeedback["updates"]
            val cardShape = RoundedCornerShape(14.dp)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionBadgeRow(
                    title = "KOREDS APP UPDATES",
                    countBadge = "v${BuildConfig.VERSION_NAME}",
                    accent = HardcoreGold
                )
                Surface(
                    shape = cardShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (isUpdatesFocused) 1.6.dp else 1.dp,
                        color = if (isUpdatesFocused) osAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
                                    KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f)
                                )
                            )
                        )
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
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary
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
                                        AlertCrimson
                                    } else {
                                        TextSecondary
                                    }
                                )
                            }
                        }

                        if (apkDownloadState is ApkUpdateDownloadState.Downloading) {
                            KoreConsoleProgressBar(
                                progress = apkDownloadState.progressFraction,
                                accentColor = CloudEmerald,
                                height = 6.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (updatesFeedback != null) {
                            Text(
                                text = updatesFeedback.message,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (updatesFeedback.isError) AlertCrimson else CloudEmerald
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when {
                                apkDownloadState is ApkUpdateDownloadState.Downloading -> {
                                    SettingsActionButton(
                                        label = "Cancel Download",
                                        icon = Icons.Default.Cancel,
                                        style = SettingsActionButtonStyle.DANGER,
                                        isSubFocused = focusedActionId == "updates_cancel",
                                        accentColor = osAccent,
                                        onClick = onCancelApkUpdate,
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("downloads_cancel_apk_button")
                                    )
                                }
                                availableRelease != null -> {
                                    SettingsActionButton(
                                        label = if (apkDownloadState is ApkUpdateDownloadState.ReadyToInstall) {
                                            "Install ${availableRelease.tagName}"
                                        } else {
                                            "Download ${availableRelease.tagName}"
                                        },
                                        icon = Icons.Default.NewReleases,
                                        style = SettingsActionButtonStyle.PRIMARY,
                                        isSubFocused = focusedActionId == "updates_view",
                                        accentColor = osAccent,
                                        onClick = onOpenUpdateDialog,
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("downloads_view_update_button")
                                    )
                                    SettingsActionButton(
                                        label = "Re-check",
                                        style = SettingsActionButtonStyle.SECONDARY,
                                        isSubFocused = focusedActionId == "updates_recheck",
                                        accentColor = osAccent,
                                        onClick = onCheckUpdates,
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("downloads_check_updates_button")
                                    )
                                }
                                else -> {
                                    SettingsActionButton(
                                        label = "Check for Updates",
                                        icon = Icons.Default.Refresh,
                                        style = SettingsActionButtonStyle.SECONDARY,
                                        enabled = updateCheckState !is UpdateCheckState.Checking,
                                        isSubFocused = focusedActionId == "updates_check",
                                        accentColor = osAccent,
                                        onClick = onCheckUpdates,
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("downloads_check_updates_button")
                                    )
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
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
    focusedActionId: String?,
    matchedGame: GameEntity?,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onLaunch: () -> Unit
) {
    val osAccent = LocalKoreOsTheme.current.accent
    val statusAccent = when (task.status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> osAccent
        DownloadStatus.COMPLETED -> CloudEmerald
        DownloadStatus.FAILED -> AlertCrimson
    }
    val cardShape = RoundedCornerShape(14.dp)

    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isFocused) 1.6.dp else 1.dp,
            color = if (isFocused) osAccent.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.10f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f)
                    )
                )
            )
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
                            color = TextPrimary,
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
                            color = TextSecondary,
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
                            SettingsActionButton(
                                label = "Cancel",
                                icon = Icons.Default.Cancel,
                                style = SettingsActionButtonStyle.DANGER,
                                isSubFocused = focusedActionId == "cancel_${task.romId}",
                                accentColor = osAccent,
                                onClick = onCancel,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("downloads_cancel_${task.romId}")
                            )
                        }
                        DownloadStatus.FAILED -> {
                            SettingsActionButton(
                                label = "Retry",
                                icon = Icons.Default.Refresh,
                                style = SettingsActionButtonStyle.PRIMARY,
                                isSubFocused = focusedActionId == "retry_${task.romId}",
                                accentColor = osAccent,
                                onClick = onRetry,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("downloads_retry_${task.romId}")
                            )
                            SettingsActionButton(
                                label = "Dismiss",
                                style = SettingsActionButtonStyle.SECONDARY,
                                isSubFocused = focusedActionId == "dismiss_${task.romId}",
                                accentColor = osAccent,
                                onClick = onCancel,
                                modifier = Modifier
                                    .height(38.dp)
                                    .testTag("downloads_dismiss_${task.romId}")
                            )
                        }
                        DownloadStatus.COMPLETED -> {
                            if (matchedGame != null) {
                                SettingsActionButton(
                                    label = "Launch",
                                    icon = Icons.Default.PlayArrow,
                                    style = SettingsActionButtonStyle.PRIMARY,
                                    isSubFocused = focusedActionId == "launch_${task.romId}",
                                    accentColor = CloudEmerald,
                                    onClick = onLaunch,
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("downloads_launch_${task.romId}")
                                )
                            }
                        }
                    }
                }
            }

            if (task.status == DownloadStatus.DOWNLOADING) {
                KoreConsoleProgressBar(
                    progress = task.progressFraction,
                    accentColor = osAccent,
                    height = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!task.errorMessage.isNullOrBlank()) {
                Text(
                    text = task.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = AlertCrimson,
                    modifier = Modifier.testTag("downloads_error_${task.romId}")
                )
            }
        }
    }
}
