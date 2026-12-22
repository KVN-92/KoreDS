package com.example.feature.androidapps

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.di.InlineCardFeedback
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.PageShortcutAction
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

enum class AndroidAppsFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    HIDDEN("Hidden")
}

/**
 * Pure, unit-tested 8×4 paginated grid math for the dedicated Android Apps page.
 * Handles cross-page horizontal D-pad transitions, partial final pages, and L2/R2 page jumps.
 */
internal object AndroidAppsGridMath {
    const val COLS = 8
    const val ROWS = 4
    const val PAGE_SIZE = COLS * ROWS // 32 apps per screen

    fun pageCount(totalItems: Int): Int {
        if (totalItems <= 0) return 1
        return (totalItems + PAGE_SIZE - 1) / PAGE_SIZE
    }

    fun pageOf(index: Int): Int = index.coerceAtLeast(0) / PAGE_SIZE

    fun moveFocus(currentIndex: Int, totalItems: Int, event: GridNavEvent): Int {
        if (totalItems <= 0) return 0
        val cur = currentIndex.coerceIn(0, totalItems - 1)
        val page = cur / PAGE_SIZE
        val inPage = cur % PAGE_SIZE
        val row = inPage / COLS
        val col = inPage % COLS
        val pageStart = page * PAGE_SIZE
        val pageEndExclusive = minOf(totalItems, pageStart + PAGE_SIZE)

        return when (event) {
            GridNavEvent.CONFIRM -> cur

            GridNavEvent.MOVE_LEFT -> {
                if (col > 0) {
                    cur - 1
                } else if (page > 0) {
                    val prevPageTarget = (page - 1) * PAGE_SIZE + row * COLS + (COLS - 1)
                    prevPageTarget.coerceIn(0, totalItems - 1)
                } else {
                    cur
                }
            }

            GridNavEvent.MOVE_RIGHT -> {
                val rowRightLimit = minOf(pageEndExclusive - 1, pageStart + row * COLS + (COLS - 1))
                if (cur < rowRightLimit) {
                    cur + 1
                } else if (pageStart + PAGE_SIZE < totalItems) {
                    val nextPageStart = (page + 1) * PAGE_SIZE
                    val sameRowCol0 = nextPageStart + row * COLS
                    if (sameRowCol0 < totalItems) {
                        sameRowCol0
                    } else {
                        val lastValidRowStart = ((totalItems - 1) / COLS) * COLS
                        lastValidRowStart.coerceAtLeast(nextPageStart)
                    }
                } else {
                    cur
                }
            }

            GridNavEvent.MOVE_UP -> {
                if (row > 0) cur - COLS else cur
            }

            GridNavEvent.MOVE_DOWN -> {
                val below = cur + COLS
                if (below < pageEndExclusive) {
                    below
                } else {
                    val lastRowOnThisPage = ((pageEndExclusive - 1) % PAGE_SIZE) / COLS
                    if (row < lastRowOnThisPage) {
                        pageEndExclusive - 1
                    } else {
                        cur
                    }
                }
            }

            GridNavEvent.PAGE_UP -> {
                if (page > 0) {
                    ((page - 1) * PAGE_SIZE + inPage).coerceIn(0, totalItems - 1)
                } else {
                    0
                }
            }

            GridNavEvent.PAGE_DOWN -> {
                val nextPageStart = (page + 1) * PAGE_SIZE
                if (nextPageStart < totalItems) {
                    (nextPageStart + inPage).coerceAtMost(totalItems - 1)
                } else {
                    cur
                }
            }
        }
    }
}

/**
 * Dedicated Android Page (Page 3):
 * - Displays all installed launchable Android apps in exact **8 columns × 4 rows (32 apps/page)**
 *   horizontal pages that fill the viewport without vertical scrolling and scale proportionally
 *   when swapping between `16:9` and `31:27` screens.
 * - `Confirm` launches the highlighted app.
 * - `Y` pins/unpins favorites exclusively to `Home -> Pinned Apps`.
 * - `X` hides/unhides unwanted system bloatware apps (`hiddenAndroidPackages`), toggleable via `All / Pinned / Hidden` filter (`START`).
 * - `L2 / R2` (or D-pad Left/Right at page edges / touch swipe) flips horizontal `8×4` pages.
 * - `SELECT` focuses the app search bar (`Keyboard Done` closes back to controller cursor).
 */
@Composable
fun AndroidAppsScreen(
    installedApps: List<InstalledAppInfo>,
    pinnedGames: List<GameEntity>,
    hiddenPackages: Set<String>,
    inlineFeedback: InlineCardFeedback?,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    adaptiveLayout: KoreAdaptiveLayout,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    letterJumpEvents: SharedFlow<Int> = remember { MutableSharedFlow() },
    pageShortcutEvents: SharedFlow<PageShortcutAction> = remember { MutableSharedFlow() },
    focusSearchRequestTick: Int = 0,
    quickActionBarRequestTick: Int = 0,
    onEnsureAppsLoaded: () -> Unit,
    onSetTextEditing: (Boolean) -> Unit,
    onHighlightedPackageChanged: (String?) -> Unit,
    onLaunchPinnedGame: (GameEntity) -> Unit,
    onLaunchUnpinnedApp: (InstalledAppInfo) -> Unit,
    onTogglePinToHome: (InstalledAppInfo, Boolean) -> Unit,
    onToggleHiddenPackage: (String, Boolean) -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSwitchDefaultHome: () -> Unit,
    onPageInfoChanged: (current1Based: Int, totalPages: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    var query by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(AndroidAppsFilter.ALL) }
    var focusedIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onEnsureAppsLoaded()
    }

    DisposableEffect(Unit) {
        onDispose {
            onSetTextEditing(false)
            onPageInfoChanged(1, 1)
        }
    }

    val pinnedByPackage = remember(pinnedGames) {
        pinnedGames.filter { it.isAndroidApp }.associateBy { it.filePath }
    }

    val filteredApps = remember(installedApps, pinnedByPackage, hiddenPackages, activeFilter, query) {
        val cleanQuery = query.trim()
        installedApps.filter { app ->
            val isPinned = app.packageName in pinnedByPackage
            val isHidden = app.packageName in hiddenPackages
            val matchesFilter = when (activeFilter) {
                AndroidAppsFilter.ALL -> !isHidden
                AndroidAppsFilter.PINNED -> isPinned
                AndroidAppsFilter.HIDDEN -> isHidden
            }
            val matchesQuery = cleanQuery.isEmpty() ||
                app.label.contains(cleanQuery, ignoreCase = true) ||
                app.packageName.contains(cleanQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val safeFocusedIndex = focusedIndex.coerceIn(0, (filteredApps.size - 1).coerceAtLeast(0))
    LaunchedEffect(filteredApps.size) {
        if (focusedIndex != safeFocusedIndex) {
            focusedIndex = safeFocusedIndex
        }
    }

    val totalPages = remember(filteredApps.size) {
        AndroidAppsGridMath.pageCount(filteredApps.size)
    }
    val targetPage = remember(safeFocusedIndex, totalPages) {
        AndroidAppsGridMath.pageOf(safeFocusedIndex).coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    }
    val pagerState = rememberPagerState(
        initialPage = targetPage,
        pageCount = { totalPages }
    )

    // Controller cursor drives HorizontalPager smoothly when crossing 32-app page boundaries
    LaunchedEffect(targetPage, totalPages) {
        onPageInfoChanged(targetPage + 1, totalPages)
        if (pagerState.currentPage != targetPage) {
            runCatching { pagerState.animateScrollToPage(targetPage) }
        }
    }

    // Touch swipe on HorizontalPager syncs controller cursor onto the newly settled page
    LaunchedEffect(pagerState.settledPage, filteredApps.size) {
        val settled = pagerState.settledPage
        if (filteredApps.isNotEmpty() && AndroidAppsGridMath.pageOf(safeFocusedIndex) != settled) {
            val newIdx = (settled * AndroidAppsGridMath.PAGE_SIZE).coerceIn(0, filteredApps.lastIndex)
            focusedIndex = newIdx
        }
    }

    val highlightedApp = filteredApps.getOrNull(safeFocusedIndex)
    LaunchedEffect(highlightedApp?.packageName) {
        onHighlightedPackageChanged(highlightedApp?.packageName)
    }

    // SELECT -> focus search box
    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > 0) {
            onSetTextEditing(true)
            runCatching {
                searchFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    // START -> cycle All / Pinned / Hidden filter
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0) {
            val entries = AndroidAppsFilter.entries
            val next = entries[(entries.indexOf(activeFilter) + 1) % entries.size]
            activeFilter = next
            focusedIndex = 0
        }
    }

    val latestApps by rememberUpdatedState(filteredApps)
    val latestIdx by rememberUpdatedState(safeFocusedIndex)
    val latestPinnedMap by rememberUpdatedState(pinnedByPackage)
    val latestHiddenSet by rememberUpdatedState(hiddenPackages)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)

    val launchAppCoordinated: (InstalledAppInfo) -> Unit = { app ->
        val pinnedEntity = latestPinnedMap[app.packageName]
        if (pinnedEntity != null) {
            onLaunchPinnedGame(pinnedEntity)
        } else {
            onLaunchUnpinnedApp(app)
        }
    }

    // D-pad / Left Stick / Right Stick Page / Confirm across the 8×4 matrix
    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            val apps = latestApps
            if (apps.isEmpty()) return@collect
            val cur = latestIdx.coerceIn(0, apps.lastIndex)
            if (event == GridNavEvent.CONFIRM) {
                launchAppCoordinated(apps[cur])
                return@collect
            }
            val next = AndroidAppsGridMath.moveFocus(
                currentIndex = cur,
                totalItems = apps.size,
                event = event
            )
            if (next != cur) {
                HapticHelper.performFocusTick(context, latestHaptics)
                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                focusedIndex = next
            } else {
                HapticHelper.performBoundaryThud(context, latestHaptics)
                UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
            }
        }
    }

    // L2 / R2 triggers flip horizontal 8×4 pages directly
    LaunchedEffect(letterJumpEvents) {
        letterJumpEvents.collect { delta ->
            val apps = latestApps
            if (apps.isEmpty()) return@collect
            val cur = latestIdx.coerceIn(0, apps.lastIndex)
            val pageEvent = if (delta < 0) GridNavEvent.PAGE_UP else GridNavEvent.PAGE_DOWN
            val next = AndroidAppsGridMath.moveFocus(
                currentIndex = cur,
                totalItems = apps.size,
                event = pageEvent
            )
            if (next != cur) {
                focusedIndex = next
            } else {
                HapticHelper.performBoundaryThud(context, latestHaptics)
                UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
            }
        }
    }

    LaunchedEffect(pageShortcutEvents) {
        pageShortcutEvents.collect { shortcut ->
            val app = latestApps.getOrNull(latestIdx) ?: return@collect
            when (shortcut) {
                PageShortcutAction.SECONDARY_Y -> {
                    val currentlyPinned = app.packageName in latestPinnedMap
                    onTogglePinToHome(app, !currentlyPinned)
                }
                PageShortcutAction.TERTIARY_X -> {
                    val currentlyHidden = app.packageName in latestHiddenSet
                    onToggleHiddenPackage(app.packageName, !currentlyHidden)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = adaptiveLayout.screenHorizontalPadding,
                end = adaptiveLayout.screenHorizontalPadding,
                top = if (adaptiveLayout.isCompactHeight) 4.dp else 6.dp,
                bottom = if (adaptiveLayout.isCompactHeight) 6.dp else 10.dp
            )
            .testTag("android_apps_screen")
    ) {
        // Slim Top Search + Filter + Page Indicator + System Launcher Utilities Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactAndroidSearchBox(
                query = query,
                onQueryChange = {
                    query = it
                    focusedIndex = 0
                },
                onClearQuery = {
                    query = ""
                    focusedIndex = 0
                },
                focusRequester = searchFocusRequester,
                onFocusChanged = { isFocused ->
                    if (isFocused) onSetTextEditing(true)
                },
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onSetTextEditing(false)
                },
                modifier = Modifier.weight(1f)
            )

            AndroidAppsFilter.entries.forEach { filter ->
                val count = when (filter) {
                    AndroidAppsFilter.ALL -> installedApps.count { it.packageName !in hiddenPackages }
                    AndroidAppsFilter.PINNED -> installedApps.count { it.packageName in pinnedByPackage }
                    AndroidAppsFilter.HIDDEN -> installedApps.count { it.packageName in hiddenPackages }
                }
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = {
                        activeFilter = filter
                        focusedIndex = 0
                    },
                    label = {
                        Text(
                            text = "${filter.label} ($count)",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("android_filter_${filter.name.lowercase()}")
                )
            }

            if (totalPages > 1) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KoreCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("android_apps_page_badge")
                ) {
                    Text(
                        text = "${targetPage + 1} / $totalPages",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = KoreCyan,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedIconButton(
                onClick = onOpenSystemSettings,
                modifier = Modifier.testTag("android_system_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Open Android System Settings",
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedIconButton(
                onClick = onSwitchDefaultHome,
                modifier = Modifier.testTag("android_default_home_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Switch Default Home Launcher",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (inlineFeedback != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = inlineFeedback.message,
                style = MaterialTheme.typography.labelSmall,
                color = if (inlineFeedback.isError) MaterialTheme.colorScheme.error else CloudEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("android_apps_inline_feedback")
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Full-Stage Zero-Scroll 8×4 Horizontal Pages
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val gridW = maxWidth
            val gridH = maxHeight
            val hGap = (gridW * 0.009f).coerceIn(4.dp, 10.dp)
            val vGap = (gridH * 0.016f).coerceIn(4.dp, 10.dp)
            val tileWidth = ((gridW - hGap * (AndroidAppsGridMath.COLS - 1)) / AndroidAppsGridMath.COLS.toFloat())
                .coerceAtLeast(28.dp)
            val tileHeight = ((gridH - vGap * (AndroidAppsGridMath.ROWS - 1)) / AndroidAppsGridMath.ROWS.toFloat())
                .coerceAtLeast(30.dp)

            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Android,
                            contentDescription = null,
                            tint = KoreCyan.copy(alpha = 0.7f),
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = when (activeFilter) {
                                AndroidAppsFilter.PINNED -> "No pinned Android apps yet. Highlight any app and press Y to pin it to Home."
                                AndroidAppsFilter.HIDDEN -> "No hidden apps. Press X on unwanted system apps to hide them from All."
                                AndroidAppsFilter.ALL -> if (query.isNotBlank()) {
                                    "No installed apps match \"$query\"."
                                } else {
                                    "Scanning installed Android applications…"
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("android_apps_grid")
                ) { pageIndex ->
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(vGap)
                    ) {
                        for (row in 0 until AndroidAppsGridMath.ROWS) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(tileHeight),
                                horizontalArrangement = Arrangement.spacedBy(hGap)
                            ) {
                                for (col in 0 until AndroidAppsGridMath.COLS) {
                                    val globalIdx = pageIndex * AndroidAppsGridMath.PAGE_SIZE +
                                        row * AndroidAppsGridMath.COLS + col
                                    val app = filteredApps.getOrNull(globalIdx)
                                    if (app != null) {
                                        val isPinned = app.packageName in pinnedByPackage
                                        val isHidden = app.packageName in hiddenPackages
                                        AndroidApp8x4Tile(
                                            app = app,
                                            tileWidth = tileWidth,
                                            tileHeight = tileHeight,
                                            isFocused = globalIdx == safeFocusedIndex,
                                            isPinned = isPinned,
                                            isHidden = isHidden,
                                            onSelectAndLaunch = {
                                                focusedIndex = globalIdx
                                                launchAppCoordinated(app)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    } else {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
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
}

@Composable
private fun CompactAndroidSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
        cursorBrush = SolidColor(KoreCyan),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { state ->
                isFocused = state.isFocused
                onFocusChanged(state.isFocused)
            }
            .clickable {
                onFocusChanged(true)
                runCatching {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
            .testTag("android_apps_search_input"),
        decorationBox = { innerTextField ->
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                border = BorderStroke(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = if (isFocused) KoreCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = if (isFocused) KoreCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search Android apps…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotBlank()) {
                        IconButton(onClick = onClearQuery) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun AndroidApp8x4Tile(
    app: InstalledAppInfo,
    tileWidth: Dp,
    tileHeight: Dp,
    isFocused: Boolean,
    isPinned: Boolean,
    isHidden: Boolean,
    onSelectAndLaunch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconBitmap = rememberAndroidAppIcon(app.packageName)
    val minCell = minOf(tileWidth, tileHeight)
    val cornerRadius = (minCell * 0.17f).coerceIn(8.dp, 14.dp)
    val iconSize = (minCell * 0.48f).coerceIn(18.dp, 46.dp)
    val iconCorner = (iconSize * 0.24f).coerceIn(5.dp, 12.dp)
    val badgeIconSize = (minCell * 0.15f).coerceIn(9.dp, 13.dp)
    val labelGap = (tileHeight * 0.06f).coerceIn(2.dp, 6.dp)
    val padH = (tileWidth * 0.07f).coerceIn(3.dp, 8.dp)
    val padV = (tileHeight * 0.07f).coerceIn(3.dp, 8.dp)
    val labelFontSize = when {
        tileWidth < 62.dp || tileHeight < 52.dp -> 9.sp
        tileWidth < 86.dp || tileHeight < 70.dp -> 10.sp
        else -> 11.sp
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.035f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "android_8x4_tile_scale"
    )

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = when {
                isFocused -> MaterialTheme.colorScheme.primary
                isPinned -> HardcoreGold.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        ),
        shadowElevation = if (isFocused) 6.dp else 0.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(onClick = onSelectAndLaunch)
            .testTag("android_app_card_${app.packageName}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            KoreCyan.copy(alpha = if (isFocused) 0.18f else 0.06f),
                            ObsidianDeck
                        )
                    )
                )
                .padding(horizontal = padH, vertical = padV)
        ) {
            if (isPinned) {
                Surface(
                    color = HardcoreGold.copy(alpha = 0.20f),
                    shape = CircleShape,
                    border = BorderStroke(0.8.dp, HardcoreGold.copy(alpha = 0.7f)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = "Pinned to Home",
                        tint = HardcoreGold,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(badgeIconSize)
                    )
                }
            } else if (isHidden) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VisibilityOff,
                        contentDescription = "Hidden app",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(badgeIconSize)
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(RoundedCornerShape(iconCorner))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(iconCorner),
                        color = KoreCyan.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.size(iconSize)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = app.label.take(2).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = labelFontSize
                                ),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(labelGap))

                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = labelFontSize,
                        lineHeight = (labelFontSize.value + 2f).sp,
                        fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isFocused) Color.White else Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
