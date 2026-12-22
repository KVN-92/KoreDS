package com.example.feature.androidapps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.di.InlineCardFeedback
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.library.scrollGridWithLookahead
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
 * Dedicated Android Page (Page 3):
 * - Displays all installed launchable Android apps in a controller-navigable grid with native icons.
 * - `Confirm` launches the highlighted app.
 * - `Y` pins/unpins favorites exclusively to `Home -> Pinned Apps`.
 * - `X` hides/unhides unwanted system bloatware apps (`hiddenAndroidPackages`), toggleable via `All / Pinned / Hidden` filter (`START`).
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    var query by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(AndroidAppsFilter.ALL) }
    var focusedIndex by rememberSaveable { mutableIntStateOf(0) }
    var columns by remember { mutableIntStateOf(4) }

    LaunchedEffect(Unit) {
        onEnsureAppsLoaded()
    }

    DisposableEffect(Unit) {
        onDispose {
            onSetTextEditing(false)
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
    val latestCols by rememberUpdatedState(columns)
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

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            val apps = latestApps
            if (apps.isEmpty()) return@collect
            val cur = latestIdx.coerceIn(0, apps.lastIndex)
            val cols = latestCols.coerceAtLeast(1)
            when (event) {
                GridNavEvent.CONFIRM -> launchAppCoordinated(apps[cur])
                GridNavEvent.MOVE_LEFT -> {
                    if (cur > 0) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedIndex = cur - 1
                        scrollGridWithLookahead(gridState, cur - 1, cols, movingDown = false)
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_RIGHT -> {
                    if (cur < apps.lastIndex) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedIndex = cur + 1
                        scrollGridWithLookahead(gridState, cur + 1, cols, movingDown = true)
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_UP -> {
                    if (cur - cols >= 0) {
                        val next = cur - cols
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedIndex = next
                        scrollGridWithLookahead(gridState, next, cols, movingDown = false)
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_DOWN -> {
                    val next = if (cur + cols <= apps.lastIndex) {
                        cur + cols
                    } else if (cur / cols < apps.lastIndex / cols) {
                        apps.lastIndex
                    } else {
                        cur
                    }
                    if (next != cur) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedIndex = next
                        scrollGridWithLookahead(gridState, next, cols, movingDown = true)
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.PAGE_UP -> {
                    val next = (cur - cols * 2).coerceAtLeast(0)
                    if (next != cur) {
                        focusedIndex = next
                        scrollGridWithLookahead(gridState, next, cols, movingDown = false)
                    }
                }
                GridNavEvent.PAGE_DOWN -> {
                    val next = (cur + cols * 2).coerceAtMost(apps.lastIndex)
                    if (next != cur) {
                        focusedIndex = next
                        scrollGridWithLookahead(gridState, next, cols, movingDown = true)
                    }
                }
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
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
            .testTag("android_apps_screen")
    ) {
        Spacer(modifier = Modifier.height(if (adaptiveLayout.isCompactHeight) 4.dp else 8.dp))

        // Top Search + Filter + System Launcher Utilities Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    focusedIndex = 0
                },
                placeholder = {
                    Text(
                        text = "Search Android apps…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onSetTextEditing(false)
                    }
                ),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(searchFocusRequester)
                    .testTag("android_apps_search_input")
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
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("android_filter_${filter.name.lowercase()}")
                )
            }

            OutlinedIconButton(
                onClick = onOpenSystemSettings,
                modifier = Modifier.testTag("android_system_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Open Android System Settings",
                    modifier = Modifier.size(20.dp)
                )
            }

            OutlinedIconButton(
                onClick = onSwitchDefaultHome,
                modifier = Modifier.testTag("android_default_home_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Switch Default Home Launcher",
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (inlineFeedback != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = inlineFeedback.message,
                style = MaterialTheme.typography.bodySmall,
                color = if (inlineFeedback.isError) MaterialTheme.colorScheme.error else CloudEmerald,
                modifier = Modifier.testTag("android_apps_inline_feedback")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val computedCols = ((maxWidth + adaptiveLayout.gridSpacing) / (152.dp + adaptiveLayout.gridSpacing))
                .toInt()
                .coerceIn(2, 6)
            LaunchedEffect(computedCols) {
                columns = computedCols
            }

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
                            modifier = Modifier.size(40.dp)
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
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(computedCols),
                    verticalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                    horizontalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("android_apps_grid")
                ) {
                    itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { index, app ->
                        val isPinned = app.packageName in pinnedByPackage
                        val isHidden = app.packageName in hiddenPackages
                        AndroidAppTileCard(
                            app = app,
                            isFocused = index == safeFocusedIndex,
                            isPinned = isPinned,
                            isHidden = isHidden,
                            onSelectAndLaunch = {
                                val alreadyFocused = (index == safeFocusedIndex)
                                focusedIndex = index
                                if (alreadyFocused) {
                                    launchAppCoordinated(app)
                                } else {
                                    launchAppCoordinated(app)
                                }
                            },
                            onTogglePin = {
                                focusedIndex = index
                                onTogglePinToHome(app, !isPinned)
                            },
                            onToggleHidden = {
                                focusedIndex = index
                                onToggleHiddenPackage(app.packageName, !isHidden)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidAppTileCard(
    app: InstalledAppInfo,
    isFocused: Boolean,
    isPinned: Boolean,
    isHidden: Boolean,
    onSelectAndLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHidden: () -> Unit
) {
    val iconBitmap = rememberAndroidAppIcon(app.packageName)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = when {
                isFocused -> MaterialTheme.colorScheme.primary
                isPinned -> HardcoreGold.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSelectAndLaunch)
            .testTag("android_app_card_${app.packageName}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            KoreCyan.copy(alpha = if (isFocused) 0.16f else 0.07f),
                            ObsidianDeck
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("android_pin_${app.packageName}")
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) "Unpin from Home" else "Pin to Home",
                        tint = if (isPinned) HardcoreGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                if (isPinned) {
                    Surface(
                        color = HardcoreGold.copy(alpha = 0.18f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "HOME",
                            style = MaterialTheme.typography.labelSmall,
                            color = HardcoreGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                } else if (isHidden) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "HIDDEN",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleHidden,
                    modifier = Modifier.testTag("android_hide_${app.packageName}")
                ) {
                    Icon(
                        imageVector = if (isHidden) Icons.Outlined.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (isHidden) "Unhide app" else "Hide bloatware app",
                        tint = if (isHidden) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KoreCyan.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = app.label.take(2).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = app.label,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 180.dp)
                    .padding(top = 2.dp)
            )
        }
    }
}
