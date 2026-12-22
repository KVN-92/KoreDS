package com.example.feature.gamecompanion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GameEntity
import com.example.data.remote.RaAchievementItem
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlin.math.abs

const val COMPANION_PAGE_BANNER_DURATION_MS = 2_000L
const val COMPANION_TWO_FINGER_SWIPE_FRACTION = 0.30f

fun companionWidgetIcon(widget: GameCompanionWidget): ImageVector = when (widget) {
    GameCompanionWidget.TROPHIES -> Icons.Default.EmojiEvents
    GameCompanionWidget.SPEEDRUN -> Icons.Default.Timer
    GameCompanionWidget.NOTES -> Icons.Default.EditNote
    GameCompanionWidget.QUICK_APPS -> Icons.Default.Apps
    GameCompanionWidget.WALKTHROUGH -> Icons.Default.Search
    GameCompanionWidget.VITALS -> Icons.Default.MonitorHeart
}

/**
 * 100% Full-Screen Edge-to-Edge Customizable In-Game Companion Deck.
 *
 * Navigation & Chrome:
 * - Zero persistent top tab bar, zero pill strip, zero permanent indicator dots
 * - Two-finger horizontal swipe (>= 30% screen width) switches smoothly between Home and up to 4
 *   custom pages with seamless wrap-around looping and a light tactile tick (following Focus Haptics)
 * - Compact frosted obsidian drop-down pill (icon + page name only) slides from top center for
 *   2 seconds on initial launch and on every page switch, then hides completely
 * - Tap the drop-down pill while visible (or the Add/Customize Tabs button on Home) to edit tabs
 */
@Composable
fun GameCompanionDeck(
    game: GameEntity,
    profile: GameCompanionProfile,
    sessionElapsedMs: Long,
    speedrunState: SpeedrunLiveState,
    showCentiseconds: Boolean,
    splitHapticsEnabled: Boolean,
    focusHapticsEnabled: Boolean = true,
    isRaConfigured: Boolean,
    raAchievements: List<RaAchievementItem>,
    isRaRefreshing: Boolean,
    raAutoRefresh60sEnabled: Boolean,
    activeWalkthroughEngine: WalkthroughSearchEngine,
    installedApps: List<InstalledAppInfo>,
    effectiveRomsPath: String,
    isManualOledDimmed: Boolean,
    isPreviewMode: Boolean = false,
    onToggleWidget: (GameCompanionWidget) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onResetHomeOnly: () -> Unit,
    onTogglePinAchievement: (Int) -> Unit,
    onRefreshRaNow: () -> Unit,
    onSetRaAutoRefresh60s: (Boolean) -> Unit,
    onStartSpeedrun: () -> Unit,
    onPauseSpeedrun: () -> Unit,
    onSplitSpeedrun: () -> SpeedrunRecordedSplit?,
    onUndoSpeedrunSplit: () -> Unit,
    onRequestResetSpeedrun: () -> Unit,
    onConfirmResetSpeedrun: () -> Unit,
    onDismissResetSpeedrun: () -> Unit,
    onConfirmSavePb: () -> Unit,
    onDeclineSavePb: () -> Unit,
    onAddSpeedrunSplit: (String) -> Unit,
    onRenameSpeedrunSplit: (String, String) -> Unit,
    onDeleteSpeedrunSplit: (String) -> Unit,
    onMoveSpeedrunSplit: (Int, Int) -> Unit,
    onNotesChanged: (String) -> Unit,
    onAppendNoteSnippet: (String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onAddPinnedApp: (String) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onLaunchAppOnSecondScreen: (String) -> Unit,
    onSelectWalkthroughEngine: (WalkthroughSearchEngine) -> Unit,
    onLaunchUrlOnSecondScreen: (String) -> Unit,
    onSetManualOledDimmed: (Boolean) -> Unit,
    onReturnToKoreDs: () -> Unit,
    onClosePreview: () -> Unit = {},
    onRequestImeFocus: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTabs = remember(profile.enabledWidgets) {
        CompanionProfileRules.normalizeWidgets(profile.enabledWidgets)
    }
    val totalPageCount = 1 + customTabs.size

    var currentPage by remember(game.id) { mutableIntStateOf(0) }
    var lastSwipeDirection by remember(game.id) { mutableIntStateOf(1) }
    var bannerTriggerTick by remember(game.id) { mutableIntStateOf(1) }
    var isBannerVisible by remember(game.id) { mutableStateOf(true) }
    var showReorderSheet by remember(game.id) { mutableStateOf(false) }
    var containerWidthPx by remember { mutableIntStateOf(0) }

    // Clamp active page safely if user removes custom tabs
    LaunchedEffect(totalPageCount) {
        if (currentPage >= totalPageCount) {
            currentPage = 0
            bannerTriggerTick++
        }
    }

    // Show frosted drop-down pill for 2 seconds on initial launch and on every page switch
    LaunchedEffect(bannerTriggerTick, game.id) {
        isBannerVisible = true
        delay(COMPANION_PAGE_BANNER_DURATION_MS)
        isBannerVisible = false
    }

    val activePageIcon: ImageVector = remember(currentPage, customTabs) {
        if (currentPage == 0) {
            Icons.Default.Home
        } else {
            customTabs.getOrNull(currentPage - 1)?.let(::companionWidgetIcon) ?: Icons.Default.Home
        }
    }
    val activePageTitle: String = remember(currentPage, customTabs) {
        if (currentPage == 0) {
            "Home"
        } else {
            customTabs.getOrNull(currentPage - 1)?.label ?: "Home"
        }
    }

    val switchPageByDelta: (Int) -> Unit = { delta ->
        if (totalPageCount > 1 && !showReorderSheet && !isManualOledDimmed) {
            val nextPage = CompanionProfileRules.wrapPageIndex(
                currentIndex = currentPage,
                delta = delta,
                totalPages = totalPageCount
            )
            lastSwipeDirection = if (delta >= 0) 1 else -1
            currentPage = nextPage
            bannerTriggerTick++
            HapticHelper.performFocusTick(context, focusHapticsEnabled)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianDeck)
            .onSizeChanged { containerWidthPx = it.width }
            // Two-finger horizontal swipe detector (>= 30% container width) on Initial pass:
            // never conflicts with single-finger Notes typing, vertical scrolling, or horizontal chip rows
            .pointerInput(totalPageCount, currentPage, showReorderSheet, isManualOledDimmed, focusHapticsEnabled) {
                if (totalPageCount <= 1 || showReorderSheet || isManualOledDimmed) return@pointerInput
                awaitPointerEventScope {
                    var trackingTwoFingers = false
                    var startCentroidX = 0f
                    var startCentroidY = 0f
                    var triggeredThisGesture = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }

                        if (pressed.size >= 2) {
                            val p0 = pressed[0].position
                            val p1 = pressed[1].position
                            val cx = (p0.x + p1.x) / 2f
                            val cy = (p0.y + p1.y) / 2f

                            if (!trackingTwoFingers) {
                                trackingTwoFingers = true
                                startCentroidX = cx
                                startCentroidY = cy
                                triggeredThisGesture = false
                            } else if (!triggeredThisGesture) {
                                val dx = cx - startCentroidX
                                val dy = cy - startCentroidY
                                val thresholdPx = (containerWidthPx.takeIf { it > 0 } ?: size.width)
                                    .toFloat() * COMPANION_TWO_FINGER_SWIPE_FRACTION

                                if (thresholdPx > 0f && abs(dx) >= thresholdPx && abs(dx) > abs(dy) * 1.15f) {
                                    triggeredThisGesture = true
                                    pressed.forEach { it.consume() }
                                    val delta = if (dx < 0f) +1 else -1
                                    switchPageByDelta(delta)
                                }
                            } else {
                                // Keep consuming remaining events of the already-triggered 2-finger gesture
                                pressed.forEach { it.consume() }
                            }
                        } else {
                            trackingTwoFingers = false
                            triggeredThisGesture = false
                        }
                    }
                }
            }
            .testTag("game_companion_deck")
    ) {
        // 100% Edge-to-Edge Full-Screen Active Widget Viewport (Zero permanent top/bottom bars)
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = lastSwipeDirection >= 0
                val enter = slideInHorizontally(tween(220)) { width -> if (forward) width / 3 else -width / 3 } +
                    fadeIn(tween(180))
                val exit = slideOutHorizontally(tween(200)) { width -> if (forward) -width / 3 else width / 3 } +
                    fadeOut(tween(160))
                enter togetherWith exit
            },
            label = "companion_fullscreen_page",
            modifier = Modifier
                .fillMaxSize()
                .testTag("companion_fullscreen_viewport")
        ) { page ->
            if (page == 0) {
                CompanionHomeTab(
                    game = game,
                    profile = profile,
                    sessionElapsedMs = sessionElapsedMs,
                    showCentiseconds = showCentiseconds,
                    isPreviewMode = isPreviewMode,
                    onOpenAddCustomTab = { showReorderSheet = true },
                    onSleepSecondScreen = { onSetManualOledDimmed(true) },
                    onReturnToKoreDs = if (isPreviewMode) onClosePreview else onReturnToKoreDs
                )
            } else {
                val widget = customTabs.getOrNull(page - 1)
                when (widget) {
                    GameCompanionWidget.TROPHIES -> CompanionTrophiesWidget(
                        achievements = raAchievements,
                        pinnedIds = profile.pinnedAchievementIds,
                        isRaConfigured = isRaConfigured,
                        isRefreshing = isRaRefreshing,
                        autoRefresh60sEnabled = raAutoRefresh60sEnabled,
                        onTogglePin = onTogglePinAchievement,
                        onRefreshNow = onRefreshRaNow,
                        onSetAutoRefresh60s = onSetRaAutoRefresh60s
                    )

                    GameCompanionWidget.SPEEDRUN -> CompanionSpeedrunWidget(
                        gameId = game.id,
                        profile = profile,
                        liveState = speedrunState,
                        showCentiseconds = showCentiseconds,
                        splitHapticsEnabled = splitHapticsEnabled,
                        onStartRun = onStartSpeedrun,
                        onPauseRun = onPauseSpeedrun,
                        onSplit = onSplitSpeedrun,
                        onUndoSplit = onUndoSpeedrunSplit,
                        onRequestReset = onRequestResetSpeedrun,
                        onConfirmReset = onConfirmResetSpeedrun,
                        onDismissReset = onDismissResetSpeedrun,
                        onConfirmSavePb = onConfirmSavePb,
                        onDeclineSavePb = onDeclineSavePb,
                        onAddSplit = onAddSpeedrunSplit,
                        onRenameSplit = onRenameSpeedrunSplit,
                        onDeleteSplit = onDeleteSpeedrunSplit,
                        onMoveSplit = onMoveSpeedrunSplit,
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.NOTES -> CompanionNotesWidget(
                        gameId = game.id,
                        notesText = profile.notesText,
                        checklist = profile.checklist,
                        sessionElapsedMs = sessionElapsedMs,
                        onNotesChanged = onNotesChanged,
                        onAppendSnippet = onAppendNoteSnippet,
                        onAddChecklistItem = onAddChecklistItem,
                        onToggleChecklistItem = onToggleChecklistItem,
                        onDeleteChecklistItem = onDeleteChecklistItem,
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.QUICK_APPS -> CompanionQuickAppsWidget(
                        pinnedPackages = profile.pinnedAppPackages,
                        installedApps = installedApps,
                        onAddApp = onAddPinnedApp,
                        onRemoveApp = onRemovePinnedApp,
                        onLaunchAppOnSecondScreen = onLaunchAppOnSecondScreen,
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.WALKTHROUGH -> CompanionWalkthroughWidget(
                        game = game,
                        activeEngine = activeWalkthroughEngine,
                        onSelectEngine = onSelectWalkthroughEngine,
                        onLaunchUrlOnSecondScreen = onLaunchUrlOnSecondScreen,
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.VITALS -> CompanionVitalsWidget(
                        game = game,
                        sessionElapsedMs = sessionElapsedMs,
                        effectiveRomsPath = effectiveRomsPath,
                        isOledDimmed = isManualOledDimmed,
                        onToggleOledDim = { onSetManualOledDimmed(!isManualOledDimmed) }
                    )

                    null -> Unit
                }
            }
        }

        // Temporary 2-Second Frosted Obsidian Drop-Down Page Notification Pill (Icon + Page Name only)
        // Tapping while visible opens Customize / Reorder Tabs
        AnimatedVisibility(
            visible = isBannerVisible && !showReorderSheet && !isManualOledDimmed,
            enter = slideInVertically(animationSpec = tween(220)) { -it } + fadeIn(tween(180)),
            exit = slideOutVertically(animationSpec = tween(220)) { -it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ObsidianDeck.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.45f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { showReorderSheet = true }
                    .testTag("companion_page_dropdown_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = activePageIcon,
                        contentDescription = activePageTitle,
                        tint = KoreCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = activePageTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Inline Customize & Reorder sheet overlay
        if (showReorderSheet) {
            GameCompanionReorderSheet(
                gameTitle = game.displayTitle,
                enabledWidgets = customTabs,
                onToggleWidget = onToggleWidget,
                onMoveWidget = onMoveWidget,
                onResetHomeOnly = {
                    onResetHomeOnly()
                    currentPage = 0
                    bannerTriggerTick++
                },
                onDismiss = { showReorderSheet = false }
            )
        }

        // Pure AMOLED Black Sleep 2nd Screen overlay — tap anywhere to wake
        if (isManualOledDimmed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AmoledBlack)
                    .clickable { onSetManualOledDimmed(false) }
                    .testTag("companion_oled_sleep_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "2nd Screen Sleeping • Tap anywhere to wake",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.22f)
                )
            }
        }
    }
}

/**
 * Fixed Home Page (Slot 0) shown for every game:
 * Boxart, live session clock, lifetime playtime, RetroAchievements summary, Speedrun PB,
 * Notes/Checklist count, clean Add Custom Tab button, and Sleep 2nd Screen + Return to KoreDS buttons.
 */
@Composable
private fun CompanionHomeTab(
    game: GameEntity,
    profile: GameCompanionProfile,
    sessionElapsedMs: Long,
    showCentiseconds: Boolean,
    isPreviewMode: Boolean,
    onOpenAddCustomTab: () -> Unit,
    onSleepSecondScreen: () -> Unit,
    onReturnToKoreDs: () -> Unit
) {
    val consoleName = remember(game.consoleSlug) {
        ConsoleCatalog.getBySlug(game.consoleSlug)?.displayName ?: game.consoleSlug.uppercase()
    }
    val trophiesSummary = remember(game.raTotalAchievements, game.raUnlockedSoftcore, game.raUnlockedHardcore) {
        if (game.raTotalAchievements > 0) {
            val best = maxOf(game.raUnlockedHardcore, game.raUnlockedSoftcore)
            "$best / ${game.raTotalAchievements}"
        } else {
            "Not linked"
        }
    }
    val notesCountSummary = remember(profile.notesText, profile.checklist) {
        val hasNotes = profile.notesText.isNotBlank()
        val checklistTotal = profile.checklist.size
        val checklistDone = profile.checklist.count { it.isChecked }
        when {
            hasNotes && checklistTotal > 0 -> "Note • $checklistDone/$checklistTotal"
            checklistTotal > 0 -> "$checklistDone/$checklistTotal tasks"
            hasNotes -> "${profile.notesText.lines().count { it.isNotBlank() }} line(s)"
            else -> "Empty"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("companion_home_tab"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero game header with Boxart + Title + Console + Live badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SlateElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .width(74.dp)
                    .aspectRatio(0.75f)
            ) {
                if (!game.boxartUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = game.boxartUrl,
                        contentDescription = "${game.displayTitle} boxart",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = game.displayTitle,
                            tint = KoreCyan,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isPreviewMode) HardcoreGold.copy(alpha = 0.16f) else CloudEmerald.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (isPreviewMode) "LIVE PREVIEW" else "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isPreviewMode) HardcoreGold else CloudEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (profile.enabledWidgets.isEmpty()) {
                        consoleName
                    } else {
                        "$consoleName • 2-finger swipe to switch pages"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // At-a-glance stats grid: Session Clock, Lifetime Playtime, Trophies, Speedrun PB, Notes Count
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeStatTile(
                label = "Session",
                value = CompanionProfileRules.formatSessionClock(sessionElapsedMs),
                accent = KoreCyan,
                modifier = Modifier.weight(1f)
            )
            HomeStatTile(
                label = "Playtime",
                value = CompanionProfileRules.formatLifetimePlaytime(game.totalPlayTimeMs + sessionElapsedMs),
                accent = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            HomeStatTile(
                label = "Trophies",
                value = trophiesSummary,
                accent = HardcoreGold,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeStatTile(
                label = "Speedrun PB",
                value = profile.speedrunPbMs?.let {
                    CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds)
                } ?: "No PB yet",
                accent = CloudEmerald,
                modifier = Modifier.weight(1f)
            )
            HomeStatTile(
                label = "Notes & Tasks",
                value = notesCountSummary,
                accent = Color(0xFFC084FC),
                modifier = Modifier.weight(1f)
            )
        }

        // Clean Add / Customize Custom Tab button right on Home
        Button(
            onClick = onOpenAddCustomTab,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = KoreCyan.copy(alpha = 0.18f),
                contentColor = KoreCyan
            ),
            border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("companion_home_add_tab_button")
        ) {
            Icon(
                imageVector = if (profile.canAddMoreTabs) Icons.Default.Add else Icons.Default.Tune,
                contentDescription = "Add or customize tabs",
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (profile.enabledWidgets.isEmpty()) {
                    "Add Custom Tab (0 / $MAX_CUSTOM_COMPANION_TABS)"
                } else if (profile.canAddMoreTabs) {
                    "Add Custom Tab (${profile.enabledWidgets.size} / $MAX_CUSTOM_COMPANION_TABS)"
                } else {
                    "Customize Tabs ($MAX_CUSTOM_COMPANION_TABS / $MAX_CUSTOM_COMPANION_TABS)"
                },
                fontWeight = FontWeight.Bold
            )
        }

        // Sleep 2nd Screen & Return to KoreDS buttons right on Home
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onSleepSecondScreen,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("companion_home_sleep_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Bedtime,
                    contentDescription = "Sleep 2nd Screen",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sleep 2nd Screen", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onReturnToKoreDs,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("companion_home_return_button")
            ) {
                Icon(
                    imageVector = if (isPreviewMode) Icons.Default.Close else Icons.Default.Reply,
                    contentDescription = if (isPreviewMode) "Exit Preview" else "Return to KoreDS",
                    tint = KoreCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isPreviewMode) "Exit Preview" else "Return to KoreDS",
                    color = KoreCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
