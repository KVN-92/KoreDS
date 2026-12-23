package com.example.feature.androidapps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.KoreCompactSearchToggleButton
import com.example.ui.components.KoreConsoleIconPill
import com.example.ui.components.KoreConsoleSegmentedBar
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.KoreExpandableSearchField
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

enum class AndroidAppsFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    HIDDEN("Hidden")
}

internal data class AndroidAppAlphaSection(
    val letter: Char,
    val apps: List<InstalledAppInfo>,
    val startFlatIndex: Int,
    val startAppIndex: Int
)

internal data class AndroidAppsFocusState(
    val appIndex: Int = 0,
    val isOnRail: Boolean = false,
    val railLetter: Char = 'A'
)

/**
 * Pure, unit-tested 6×3 vertical alphabetical grid math with far-right `# A–Z` quick-jump rail.
 * Supports section-aware 2D D-pad movement, right-edge entry to the vertical rail,
 * empty-letter skipping inside the rail, and live jump scrolling.
 */
internal object AndroidAppsGridMath {
    const val COLS = 6
    const val ROWS = 3
    const val PAGE_SIZE = COLS * ROWS // 18 apps visible per viewport

    val ALPHABET_RAIL: List<Char> = listOf('#') + ('A'..'Z').toList()

    fun letterForLabel(label: String): Char {
        val ch = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
        return if (ch in 'A'..'Z') ch else '#'
    }

    fun buildSections(apps: List<InstalledAppInfo>): List<AndroidAppAlphaSection> {
        if (apps.isEmpty()) return emptyList()
        val grouped = apps.groupBy { letterForLabel(it.label) }
        val result = mutableListOf<AndroidAppAlphaSection>()
        var flatCursor = 0
        var appCursor = 0
        for (letter in ALPHABET_RAIL) {
            val bucket = grouped[letter]
                ?.sortedBy { it.label.lowercase(Locale.US) }
                ?: continue
            result.add(
                AndroidAppAlphaSection(
                    letter = letter,
                    apps = bucket,
                    startFlatIndex = flatCursor,
                    startAppIndex = appCursor
                )
            )
            flatCursor += 1 + bucket.size // 1 header item + bucket apps
            appCursor += bucket.size
        }
        return result
    }

    fun sectionForAppIndex(
        sections: List<AndroidAppAlphaSection>,
        appIndex: Int
    ): AndroidAppAlphaSection? {
        if (sections.isEmpty()) return null
        val clamped = appIndex.coerceAtLeast(0)
        return sections.firstOrNull { section ->
            clamped >= section.startAppIndex && clamped < section.startAppIndex + section.apps.size
        } ?: sections.last()
    }

    fun flatIndexForAppIndex(
        sections: List<AndroidAppAlphaSection>,
        appIndex: Int
    ): Int {
        val section = sectionForAppIndex(sections, appIndex) ?: return 0
        val offset = (appIndex - section.startAppIndex).coerceIn(0, (section.apps.size - 1).coerceAtLeast(0))
        return section.startFlatIndex + 1 + offset
    }

    fun moveGridFocus(
        state: AndroidAppsFocusState,
        sections: List<AndroidAppAlphaSection>,
        event: GridNavEvent
    ): AndroidAppsFocusState {
        if (sections.isEmpty()) return AndroidAppsFocusState()
        val totalApps = sections.sumOf { it.apps.size }
        if (totalApps <= 0) return AndroidAppsFocusState()

        if (state.isOnRail) {
            val activePos = sections.indexOfFirst { it.letter == state.railLetter }
                .takeIf { it >= 0 }
                ?: 0
            val activeSection = sections[activePos]
            return when (event) {
                GridNavEvent.MOVE_UP -> {
                    val prevPos = (activePos - 1).coerceAtLeast(0)
                    val prev = sections[prevPos]
                    AndroidAppsFocusState(
                        appIndex = prev.startAppIndex,
                        isOnRail = true,
                        railLetter = prev.letter
                    )
                }
                GridNavEvent.MOVE_DOWN -> {
                    val nextPos = (activePos + 1).coerceAtMost(sections.lastIndex)
                    val next = sections[nextPos]
                    AndroidAppsFocusState(
                        appIndex = next.startAppIndex,
                        isOnRail = true,
                        railLetter = next.letter
                    )
                }
                GridNavEvent.PAGE_UP -> {
                    val prev = sections.first()
                    AndroidAppsFocusState(
                        appIndex = prev.startAppIndex,
                        isOnRail = true,
                        railLetter = prev.letter
                    )
                }
                GridNavEvent.PAGE_DOWN -> {
                    val next = sections.last()
                    AndroidAppsFocusState(
                        appIndex = next.startAppIndex,
                        isOnRail = true,
                        railLetter = next.letter
                    )
                }
                GridNavEvent.MOVE_LEFT, GridNavEvent.CONFIRM -> {
                    AndroidAppsFocusState(
                        appIndex = activeSection.startAppIndex,
                        isOnRail = false,
                        railLetter = activeSection.letter
                    )
                }
                GridNavEvent.MOVE_RIGHT -> state.copy(railLetter = activeSection.letter)
            }
        }

        val curIdx = state.appIndex.coerceIn(0, totalApps - 1)
        val sectionPos = sections.indexOfFirst { s ->
            curIdx >= s.startAppIndex && curIdx < s.startAppIndex + s.apps.size
        }.coerceAtLeast(0)
        val section = sections[sectionPos]
        val posInSection = (curIdx - section.startAppIndex).coerceIn(0, section.apps.lastIndex)
        val row = posInSection / COLS
        val col = posInSection % COLS
        val lastRowInSection = section.apps.lastIndex / COLS

        return when (event) {
            GridNavEvent.CONFIRM -> state.copy(appIndex = curIdx, railLetter = section.letter)

            GridNavEvent.MOVE_LEFT -> {
                if (col > 0) {
                    state.copy(appIndex = curIdx - 1, railLetter = section.letter)
                } else {
                    state.copy(appIndex = curIdx, railLetter = section.letter)
                }
            }

            GridNavEvent.MOVE_RIGHT -> {
                val atRowRightEdge = col == COLS - 1
                val atSectionEnd = posInSection == section.apps.lastIndex
                if (!atRowRightEdge && !atSectionEnd) {
                    state.copy(appIndex = curIdx + 1, railLetter = section.letter)
                } else {
                    AndroidAppsFocusState(
                        appIndex = curIdx,
                        isOnRail = true,
                        railLetter = section.letter
                    )
                }
            }

            GridNavEvent.MOVE_UP -> {
                if (row > 0) {
                    state.copy(appIndex = curIdx - COLS, railLetter = section.letter)
                } else if (sectionPos > 0) {
                    val prev = sections[sectionPos - 1]
                    val prevLastRow = prev.apps.lastIndex / COLS
                    val targetInPrev = (prevLastRow * COLS + col).coerceAtMost(prev.apps.lastIndex)
                    state.copy(
                        appIndex = prev.startAppIndex + targetInPrev,
                        railLetter = prev.letter
                    )
                } else {
                    state.copy(appIndex = curIdx, railLetter = section.letter)
                }
            }

            GridNavEvent.MOVE_DOWN -> {
                val belowInSection = posInSection + COLS
                if (belowInSection < section.apps.size) {
                    state.copy(appIndex = curIdx + COLS, railLetter = section.letter)
                } else if (row < lastRowInSection) {
                    state.copy(
                        appIndex = section.startAppIndex + section.apps.lastIndex,
                        railLetter = section.letter
                    )
                } else if (sectionPos < sections.lastIndex) {
                    val next = sections[sectionPos + 1]
                    val targetInNext = col.coerceAtMost(next.apps.lastIndex)
                    state.copy(
                        appIndex = next.startAppIndex + targetInNext,
                        railLetter = next.letter
                    )
                } else {
                    state.copy(appIndex = curIdx, railLetter = section.letter)
                }
            }

            GridNavEvent.PAGE_UP -> {
                val target = (curIdx - PAGE_SIZE).coerceAtLeast(0)
                val targetSection = sectionForAppIndex(sections, target)
                state.copy(
                    appIndex = target,
                    railLetter = targetSection?.letter ?: section.letter
                )
            }

            GridNavEvent.PAGE_DOWN -> {
                val target = (curIdx + PAGE_SIZE).coerceAtMost(totalApps - 1)
                val targetSection = sectionForAppIndex(sections, target)
                state.copy(
                    appIndex = target,
                    railLetter = targetSection?.letter ?: section.letter
                )
            }
        }
    }

    fun pageCount(totalItems: Int): Int {
        if (totalItems <= 0) return 1
        return (totalItems + PAGE_SIZE - 1) / PAGE_SIZE
    }

    fun pageOf(index: Int): Int = index.coerceAtLeast(0) / PAGE_SIZE
}

/**
 * Dedicated Android Page (Page 3):
 * - Displays all installed launchable Android apps in a **6-column vertical scrolling grid**
 *   sized so 3 rows fit comfortably per viewport, with generous side padding so focus halos never clip.
 * - Groups apps beneath alphabetical dividers (`#`, `A`–`Z`) with a far-right vertical `# A–Z` rail:
 *   press D-pad Right from the rightmost column (or tap/drag the rail) to skip by letter.
 * - `L1 / R1` cycles `All / Pinned / Hidden` filter tabs.
 * - `L2 / R2` switches top-level pages.
 * - `Y` pins/unpins favorites to `Home -> Pinned Apps`; `X` hides/unhides apps.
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
    val gridState = rememberLazyGridState()

    var query by rememberSaveable { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var activeFilter by rememberSaveable { mutableStateOf(AndroidAppsFilter.ALL) }
    var focusState by remember { mutableStateOf(AndroidAppsFocusState()) }
    var lastHandledSearchTick by remember { mutableIntStateOf(0) }
    var lastHandledQuickBarTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        onEnsureAppsLoaded()
        onPageInfoChanged(1, 1)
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

    val sections = remember(filteredApps) {
        AndroidAppsGridMath.buildSections(filteredApps)
    }
    val orderedApps = remember(sections) {
        sections.flatMap { it.apps }
    }
    val availableLetters = remember(sections) {
        sections.map { it.letter }.toSet()
    }

    val safeFocusState = remember(focusState, sections, orderedApps.size) {
        if (orderedApps.isEmpty() || sections.isEmpty()) {
            AndroidAppsFocusState()
        } else {
            val clampedIdx = focusState.appIndex.coerceIn(0, orderedApps.lastIndex)
            val fallbackLetter = AndroidAppsGridMath.sectionForAppIndex(sections, clampedIdx)?.letter ?: sections.first().letter
            val validLetter = if (focusState.railLetter in availableLetters) focusState.railLetter else fallbackLetter
            focusState.copy(appIndex = clampedIdx, railLetter = validLetter)
        }
    }

    LaunchedEffect(orderedApps.size, sections.size) {
        if (focusState != safeFocusState) {
            focusState = safeFocusState
        }
    }

    // Keep the highlighted app or active rail letter header visible in the vertical grid
    LaunchedEffect(safeFocusState.appIndex, safeFocusState.isOnRail, safeFocusState.railLetter, sections) {
        if (sections.isEmpty()) return@LaunchedEffect
        val targetFlatIdx = if (safeFocusState.isOnRail) {
            sections.firstOrNull { it.letter == safeFocusState.railLetter }?.startFlatIndex ?: 0
        } else {
            AndroidAppsGridMath.flatIndexForAppIndex(sections, safeFocusState.appIndex)
        }
        val visible = gridState.layoutInfo.visibleItemsInfo
        val isVisible = visible.any { it.index == targetFlatIdx }
        if (safeFocusState.isOnRail) {
            runCatching { gridState.animateScrollToItem(targetFlatIdx) }
        } else if (!isVisible) {
            runCatching { gridState.animateScrollToItem(targetFlatIdx) }
        }
    }

    val highlightedApp = orderedApps.getOrNull(safeFocusState.appIndex)
    LaunchedEffect(highlightedApp?.packageName) {
        onHighlightedPackageChanged(highlightedApp?.packageName)
    }

    // Guarded search trigger so re-entering the tab doesn't reopen search
    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > lastHandledSearchTick) {
            lastHandledSearchTick = focusSearchRequestTick
            isSearchExpanded = true
            onSetTextEditing(true)
            runCatching {
                searchFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    // Guarded quick-action trigger -> cycle filter
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > lastHandledQuickBarTick) {
            lastHandledQuickBarTick = quickActionBarRequestTick
            val entries = AndroidAppsFilter.entries
            val next = entries[(entries.indexOf(activeFilter) + 1) % entries.size]
            activeFilter = next
            focusState = AndroidAppsFocusState()
        }
    }

    val latestSections by rememberUpdatedState(sections)
    val latestOrderedApps by rememberUpdatedState(orderedApps)
    val latestFocusState by rememberUpdatedState(safeFocusState)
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

    // D-pad / Left Stick / Right Stick Page / Confirm across the 6×3 vertical grid + A–Z rail
    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            val currentSections = latestSections
            val apps = latestOrderedApps
            if (currentSections.isEmpty() || apps.isEmpty()) return@collect
            val cur = latestFocusState
            if (event == GridNavEvent.CONFIRM && !cur.isOnRail) {
                val app = apps.getOrNull(cur.appIndex) ?: return@collect
                launchAppCoordinated(app)
                return@collect
            }
            val next = AndroidAppsGridMath.moveGridFocus(
                state = cur,
                sections = currentSections,
                event = event
            )
            if (next != cur) {
                HapticHelper.performFocusTick(context, latestHaptics)
                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                focusState = next
            } else {
                HapticHelper.performBoundaryThud(context, latestHaptics)
                UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
            }
        }
    }

    // L1 / R1 cycles All / Pinned / Hidden filters
    LaunchedEffect(letterJumpEvents) {
        letterJumpEvents.collect { delta ->
            val entries = AndroidAppsFilter.entries
            val curIdx = entries.indexOf(activeFilter)
            val nextIdx = (curIdx + if (delta < 0) -1 else 1).mod(entries.size)
            activeFilter = entries[nextIdx]
            focusState = AndroidAppsFocusState()
            HapticHelper.performFocusTick(context, latestHaptics)
            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
        }
    }

    LaunchedEffect(pageShortcutEvents) {
        pageShortcutEvents.collect { shortcut ->
            val cur = latestFocusState
            if (cur.isOnRail) return@collect
            val app = latestOrderedApps.getOrNull(cur.appIndex) ?: return@collect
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

    val osAccent = LocalKoreOsTheme.current.accent

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = adaptiveLayout.screenHorizontalPadding,
                end = adaptiveLayout.screenHorizontalPadding,
                top = 2.dp,
                bottom = 2.dp
            )
            .testTag("android_apps_screen")
    ) {
        val allCount = remember(installedApps, hiddenPackages) {
            installedApps.count { it.packageName !in hiddenPackages }
        }
        val pinnedCount = remember(installedApps, pinnedByPackage) {
            installedApps.count { it.packageName in pinnedByPackage }
        }
        val hiddenCount = remember(installedApps, hiddenPackages) {
            installedApps.count { it.packageName in hiddenPackages }
        }

        // Slim Top Filter + Utilities Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KoreConsoleSegmentedBar(
                items = AndroidAppsFilter.entries,
                selectedItem = activeFilter,
                labelFor = { it.label },
                countFor = { filter ->
                    when (filter) {
                        AndroidAppsFilter.ALL -> allCount
                        AndroidAppsFilter.PINNED -> pinnedCount
                        AndroidAppsFilter.HIDDEN -> hiddenCount
                    }
                },
                testTagFor = { filter -> "android_filter_${filter.name.lowercase()}" },
                onSelect = { filter ->
                    activeFilter = filter
                    focusState = AndroidAppsFocusState()
                },
                accentColor = osAccent,
                height = 30.dp,
                scrollable = true
            )

            Spacer(modifier = Modifier.weight(1f))

            KoreCompactSearchToggleButton(
                isExpanded = isSearchExpanded,
                hasActiveQuery = query.isNotBlank(),
                onToggle = {
                    val next = !(isSearchExpanded || query.isNotBlank())
                    isSearchExpanded = next
                    if (!next) {
                        query = ""
                        focusState = AndroidAppsFocusState()
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onSetTextEditing(false)
                    } else {
                        onSetTextEditing(true)
                    }
                },
                accentColor = osAccent,
                testTag = "android_apps_search_toggle_button",
                contentDescription = "Search Android apps"
            )

            KoreConsoleIconPill(
                icon = Icons.Default.Settings,
                contentDescription = "Open Android System Settings",
                onClick = onOpenSystemSettings,
                accentColor = osAccent,
                modifier = Modifier.testTag("android_system_settings_button")
            )

            KoreConsoleIconPill(
                icon = Icons.Default.Home,
                contentDescription = "Switch Default Home Launcher",
                onClick = onSwitchDefaultHome,
                accentColor = osAccent,
                modifier = Modifier.testTag("android_default_home_button")
            )
        }

        KoreExpandableSearchField(
            isExpanded = isSearchExpanded,
            query = query,
            placeholder = "Search Android apps…",
            onQueryChange = {
                query = it
                focusState = AndroidAppsFocusState()
            },
            onClose = {
                isSearchExpanded = false
                query = ""
                focusState = AndroidAppsFocusState()
            },
            focusRequester = searchFocusRequester,
            inputTestTag = "android_apps_search_input",
            onTextEditingChanged = onSetTextEditing
        )

        if (inlineFeedback != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = inlineFeedback.message,
                style = MaterialTheme.typography.labelSmall,
                color = if (inlineFeedback.isError) MaterialTheme.colorScheme.error else CloudEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("android_apps_inline_feedback")
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Vertical 6×3 Alphabetical Grid + Far-Right # A–Z Quick-Jump Rail
        if (orderedApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Android,
                        contentDescription = null,
                        tint = osAccent.copy(alpha = 0.72f),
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
            val railWidth = 28.dp
            val railGap = 6.dp
            val hPadding = 12.dp
            val vPadding = 8.dp
            val hSpacing = 10.dp
            val vSpacing = 8.dp
            val headerHeight = 20.dp

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val availW = (maxWidth - railWidth - railGap).coerceAtLeast(180.dp)
                val innerGridW = (availW - hPadding * 2 - hSpacing * (AndroidAppsGridMath.COLS - 1))
                    .coerceAtLeast(120.dp)
                val tileWidth = innerGridW / AndroidAppsGridMath.COLS.toFloat()
                // Exact 3-row viewport fit: top+bottom padding + 1 visible alpha divider + 3 vertical gaps (header->r1, r1->r2, r2->r3)
                val totalOverhead = vPadding * 2 + headerHeight + vSpacing * AndroidAppsGridMath.ROWS
                val tileHeight = ((maxHeight - totalOverhead) / AndroidAppsGridMath.ROWS.toFloat())
                    .coerceIn(48.dp, 120.dp)

                val activeLetter = if (safeFocusState.isOnRail) {
                    safeFocusState.railLetter
                } else {
                    AndroidAppsGridMath.sectionForAppIndex(sections, safeFocusState.appIndex)?.letter
                        ?: sections.first().letter
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(railGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(AndroidAppsGridMath.COLS),
                        state = gridState,
                        contentPadding = PaddingValues(horizontal = hPadding, vertical = vPadding),
                        horizontalArrangement = Arrangement.spacedBy(hSpacing),
                        verticalArrangement = Arrangement.spacedBy(vSpacing),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("android_apps_grid")
                    ) {
                        sections.forEach { section ->
                            item(
                                key = "header_${section.letter}",
                                contentType = "alpha_header",
                                span = { GridItemSpan(AndroidAppsGridMath.COLS) }
                            ) {
                                AndroidAlphaDividerHeader(
                                    letter = section.letter,
                                    count = section.apps.size,
                                    accent = osAccent,
                                    isActive = section.letter == activeLetter,
                                    modifier = Modifier
                                        .height(headerHeight)
                                        .testTag("android_alpha_header_${section.letter}")
                                )
                            }

                            itemsIndexed(
                                items = section.apps,
                                key = { _, app -> "${section.letter}_${app.packageName}" },
                                contentType = { _, _ -> "android_app_tile" }
                            ) { idxInSection, app ->
                                val globalIdx = section.startAppIndex + idxInSection
                                val isPinned = app.packageName in pinnedByPackage
                                val isHidden = app.packageName in hiddenPackages
                                AndroidApp6x3Tile(
                                    app = app,
                                    tileWidth = tileWidth,
                                    tileHeight = tileHeight,
                                    isFocused = !safeFocusState.isOnRail && globalIdx == safeFocusState.appIndex,
                                    isPinned = isPinned,
                                    isHidden = isHidden,
                                    onSelectAndLaunch = {
                                        focusState = AndroidAppsFocusState(
                                            appIndex = globalIdx,
                                            isOnRail = false,
                                            railLetter = section.letter
                                        )
                                        launchAppCoordinated(app)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(tileHeight)
                                )
                            }
                        }
                    }

                    AndroidAlphabetRail(
                        availableLetters = availableLetters,
                        activeLetter = activeLetter,
                        isRailFocused = safeFocusState.isOnRail,
                        accent = osAccent,
                        onSelectLetter = { chosen ->
                            val targetSection = sections.firstOrNull { it.letter == chosen } ?: return@AndroidAlphabetRail
                            if (chosen != safeFocusState.railLetter || !safeFocusState.isOnRail) {
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            }
                            focusState = AndroidAppsFocusState(
                                appIndex = targetSection.startAppIndex,
                                isOnRail = true,
                                railLetter = targetSection.letter
                            )
                        },
                        modifier = Modifier
                            .width(railWidth)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .testTag("android_apps_alpha_rail")
                    )
                }
            }
        }
    }
}

@Composable
private fun AndroidAlphaDividerHeader(
    letter: Char,
    count: Int,
    accent: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = if (isActive) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (isActive) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f)
            )
        ) {
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                ),
                color = if (isActive) accent else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
            )
        }
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
            color = Color.White.copy(alpha = 0.45f),
            maxLines = 1
        )
        HorizontalDivider(
            color = if (isActive) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.09f),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AndroidAlphabetRail(
    availableLetters: Set<Char>,
    activeLetter: Char,
    isRailFocused: Boolean,
    accent: Color,
    onSelectLetter: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    val letters = AndroidAppsGridMath.ALPHABET_RAIL
    var railHeightPx by remember { mutableIntStateOf(1) }
    val latestAvailable by rememberUpdatedState(availableLetters)
    val latestOnSelect by rememberUpdatedState(onSelectLetter)

    fun pickNearestAvailable(yPx: Float) {
        if (railHeightPx <= 0 || latestAvailable.isEmpty()) return
        val frac = (yPx / railHeightPx.toFloat()).coerceIn(0f, 0.9999f)
        val rawIdx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val exact = letters[rawIdx]
        if (exact in latestAvailable) {
            latestOnSelect(exact)
            return
        }
        // Fallback to closest non-empty letter
        val closest = latestAvailable.minByOrNull { ch ->
            kotlin.math.abs(letters.indexOf(ch) - rawIdx)
        }
        if (closest != null) {
            latestOnSelect(closest)
        }
    }

    val railShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .koreConsoleFocusHalo(
                focused = isRailFocused,
                shape = railShape,
                accentColor = accent,
                borderWidth = 1.5.dp,
                focusedScale = 1.0f,
                restingBorderColor = Color.White.copy(alpha = 0.12f),
                restingBorderWidth = 1.dp,
                enableShimmer = false
            )
            .clip(railShape)
            .background(
                if (isRailFocused) {
                    Color(0xFF141C2E).copy(alpha = 0.92f)
                } else {
                    Color(0xFF0C111D).copy(alpha = 0.72f)
                }
            )
            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset -> pickNearestAvailable(offset.y) }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    pickNearestAvailable(change.position.y)
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            letters.forEach { letter ->
                val isPresent = letter in availableLetters
                val isSelected = letter == activeLetter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .alpha(if (isPresent) 1f else 0.22f)
                        .then(
                            if (isSelected) {
                                Modifier
                                    .padding(horizontal = 3.dp)
                                    .background(
                                        color = if (isRailFocused) accent else accent.copy(alpha = 0.28f),
                                        shape = CircleShape
                                    )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = letter.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            lineHeight = 9.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                        ),
                        color = when {
                            isSelected && isRailFocused -> Color(0xFF070A12)
                            isSelected -> Color.White
                            else -> Color.White.copy(alpha = 0.80f)
                        },
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AndroidApp6x3Tile(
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
    val cornerRadius = (minCell * 0.16f).coerceIn(9.dp, 16.dp)
    val iconSize = (minCell * 0.46f).coerceIn(24.dp, 46.dp)
    val iconCorner = (iconSize * 0.24f).coerceIn(6.dp, 12.dp)
    val badgeIconSize = (minCell * 0.15f).coerceIn(9.dp, 13.dp)
    val labelGap = (tileHeight * 0.05f).coerceIn(2.dp, 6.dp)
    val padH = (tileWidth * 0.06f).coerceIn(4.dp, 10.dp)
    val padV = (tileHeight * 0.05f).coerceIn(3.dp, 8.dp)
    val labelFontSize = when {
        tileWidth < 74.dp || tileHeight < 66.dp -> 10.sp
        else -> 11.sp
    }

    val osAccent = LocalKoreOsTheme.current.accent
    val tileShape = RoundedCornerShape(cornerRadius)
    val restingBorder = when {
        isPinned -> HardcoreGold.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.10f)
    }

    Box(
        modifier = modifier
            .koreConsoleFocusHalo(
                focused = isFocused,
                shape = tileShape,
                accentColor = osAccent,
                borderWidth = 2.dp,
                focusedScale = 1.03f,
                restingBorderColor = restingBorder,
                restingBorderWidth = 1.dp,
                enableShimmer = false
            )
            .clip(tileShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (isFocused) osAccent.copy(alpha = 0.22f) else KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.86f)
                    )
                )
            )
            .clickable(onClick = onSelectAndLaunch)
            .padding(horizontal = padH, vertical = padV)
            .testTag("android_app_card_${app.packageName}")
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
                color = KoreConsoleTokens.GlassTop.copy(alpha = 0.88f),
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
                    color = osAccent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, osAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(iconSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = app.label.take(2).uppercase(Locale.US),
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
