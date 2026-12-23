package com.example.feature.gamecompanion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.GameEntity
import com.example.data.remote.RaAchievementItem
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetryReader
import com.example.ui.dualscreen.BlurredArtworkBackdrop
import com.example.ui.dualscreen.CompanionCapsuleProgressBar
import com.example.ui.dualscreen.CompanionGlassCard
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionIconPillButton
import com.example.ui.dualscreen.CompanionMetricTile
import com.example.ui.dualscreen.CompanionSlimPill
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
 * 100% Full-Screen Edge-to-Edge Atmospheric In-Game Companion Deck.
 * Features blurred artwork ambiance, frosted Obsidian glass panels, zero-scroll split Home
 * dashboard, floating bottom page-dot indicator, and ambient OLED sleep overlay.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameCompanionDeck(
    game: GameEntity,
    profile: GameCompanionProfile,
    sessionElapsedMs: Long,
    speedrunState: SpeedrunLiveState,
    tweaks: CompanionTweaksConfig = CompanionTweaksConfig.DEFAULT,
    shortcutsConfig: SpeedrunShortcutsConfig = SpeedrunShortcutsConfig.DEFAULT,
    isExternalKeyboardConnected: Boolean = false,
    pendingImportPreview: SpeedrunImportPreview? = null,
    companionNotice: String? = null,
    recentQuickApps: List<String> = emptyList(),
    recentWalkthroughQueries: List<String> = emptyList(),
    focusHapticsEnabled: Boolean = true,
    isRaConfigured: Boolean,
    raAchievements: List<RaAchievementItem>,
    isRaRefreshing: Boolean,
    activeWalkthroughEngine: WalkthroughSearchEngine,
    installedApps: List<InstalledAppInfo>,
    effectiveRomsPath: String,
    isManualOledDimmed: Boolean,
    isPreviewMode: Boolean = false,
    onSetPerGameOverride: (Boolean) -> Unit = {},
    onUpdateEffectiveTweaks: ((CompanionTweaksConfig) -> CompanionTweaksConfig) -> Unit = {},
    onResetTweaksCategory: (CompanionSettingsCategory) -> Unit = {},
    onToggleHotkeysEnabled: (Boolean) -> Unit = {},
    onDismissCompanionNotice: () -> Unit = {},
    onToggleWidget: (GameCompanionWidget) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onResetHomeOnly: () -> Unit,
    onTogglePinAchievement: (Int) -> Unit,
    onRefreshRaNow: () -> Unit,
    onStartSpeedrun: () -> Unit,
    onPauseSpeedrun: () -> Unit,
    onSplitSpeedrun: () -> SpeedrunRecordedSplit?,
    onSkipSpeedrunSegment: () -> Unit = {},
    onUndoSpeedrunSplit: () -> Unit,
    onRequestResetSpeedrun: () -> Unit,
    onConfirmResetSpeedrun: () -> Unit,
    onDismissResetSpeedrun: () -> Unit,
    onConfirmSavePb: () -> Unit,
    onDeclineSavePb: () -> Unit,
    onDismissAutoSavedPb: () -> Unit = {},
    onPromoteSimpleLaps: () -> Unit = {},
    onUpdateSpeedrunMetadata: (String, String, Long) -> Unit = { _, _, _ -> },
    onAddSpeedrunSplit: (String) -> Unit,
    onUpdateSpeedrunSplitDetails: (String, String, Long?, Long?) -> Unit = { _, _, _, _ -> },
    onDeleteSpeedrunSplit: (String) -> Unit,
    onMoveSpeedrunSplit: (Int, Int) -> Unit,
    onRequestSpeedrunImportFile: () -> Unit = {},
    onApplySpeedrunImportPreview: () -> Unit = {},
    onDismissSpeedrunImportPreview: () -> Unit = {},
    onRequestSpeedrunExportFormat: (SpeedrunExportFormat) -> Unit = {},
    onDispatchSpeedrunKeyEvent: (Int, Int, Int) -> Boolean = { _, _, _ -> false },
    onNotesChanged: (String) -> Unit,
    onAppendNoteSnippet: (String) -> Unit,
    onAddNotePage: (String) -> Unit = {},
    onDeleteNotePage: (String) -> Unit = {},
    onUpdateNotePageBody: (String, String) -> Unit = { _, _ -> },
    onAppendNotePageSnippet: (String, String) -> Unit = { _, _ -> },
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onResetAllChecklist: () -> Unit = {},
    onExportNotes: () -> Unit = {},
    onAddPinnedApp: (String) -> Unit,
    onRemovePinnedApp: (String) -> Unit,
    onMovePinnedApp: (Int, Int) -> Unit = { _, _ -> },
    onLaunchAppOnSecondScreen: (String) -> Unit,
    onSelectWalkthroughEngine: (WalkthroughSearchEngine) -> Unit,
    onLaunchUrlOnSecondScreen: (String) -> Unit,
    onRecordWalkthroughSearch: (String) -> Unit = {},
    onClearWalkthroughHistory: () -> Unit = {},
    onAddGuideBookmark: (String, String) -> Unit = { _, _ -> },
    onDeleteGuideBookmark: (String) -> Unit = {},
    onSetManualOledDimmed: (Boolean) -> Unit,
    onReturnToKoreDs: () -> Unit,
    onClosePreview: () -> Unit = {},
    onRequestImeFocus: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val consoleAccent = remember(game.consoleSlug) {
        ConsoleCatalog.getBySlug(game.consoleSlug)?.accentColorHex?.let(::Color) ?: KoreCyan
    }
    val accentColor = remember(tweaks.deck.accentChoice, consoleAccent) {
        tweaks.deck.accentChoice.resolve(consoleAccent)
    }
    val customTabs = remember(profile.enabledWidgets) {
        CompanionProfileRules.normalizeWidgets(profile.enabledWidgets)
    }
    val totalPageCount = 1 + customTabs.size

    var currentPage by remember(game.id) { mutableIntStateOf(0) }
    var lastSwipeDirection by remember(game.id) { mutableIntStateOf(1) }
    var bannerTriggerTick by remember(game.id) { mutableIntStateOf(1) }
    var isBannerVisible by remember(game.id) { mutableStateOf(tweaks.deck.bannerDurationSec > 0) }
    var showReorderSheet by remember(game.id) { mutableStateOf(false) }
    var activeTweaksSheetCategory by remember(game.id) { mutableStateOf<CompanionSettingsCategory?>(null) }
    var containerWidthPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(totalPageCount) {
        if (currentPage >= totalPageCount) {
            currentPage = 0
            bannerTriggerTick++
        }
    }

    LaunchedEffect(bannerTriggerTick, game.id, tweaks.deck.bannerDurationSec) {
        val sec = tweaks.deck.bannerDurationSec
        if (sec <= 0) {
            isBannerVisible = false
        } else {
            isBannerVisible = true
            delay(sec * 1_000L)
            isBannerVisible = false
        }
    }

    LaunchedEffect(companionNotice) {
        if (companionNotice != null) {
            delay(3_200L)
            onDismissCompanionNotice()
        }
    }

    val activePageIcon: ImageVector = remember(currentPage, customTabs) {
        if (currentPage == 0) Icons.Default.Home
        else customTabs.getOrNull(currentPage - 1)?.let(::companionWidgetIcon) ?: Icons.Default.Home
    }
    val activePageTitle: String = remember(currentPage, customTabs) {
        if (currentPage == 0) "Home"
        else customTabs.getOrNull(currentPage - 1)?.label ?: "Home"
    }

    val switchPageByDelta: (Int) -> Unit = { delta ->
        if (totalPageCount > 1 && !showReorderSheet && activeTweaksSheetCategory == null && !isManualOledDimmed) {
            val nextPage = CompanionProfileRules.wrapPageIndex(
                currentIndex = currentPage,
                delta = delta,
                totalPages = totalPageCount
            )
            lastSwipeDirection = if (delta >= 0) 1 else -1
            currentPage = nextPage
            bannerTriggerTick++
            if (tweaks.deck.swipeHapticsEnabled) {
                HapticHelper.performFocusTick(context, focusHapticsEnabled)
            }
        }
    }

    val edgeZonePx = with(density) { 36.dp.toPx() }
    val backdropModel = game.boxartUrl ?: game.titleScreenUrl

    com.example.ui.dualscreen.ProvideCompanionTextScale {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (tweaks.deck.backgroundStyle == CompanionBackgroundStyle.AMOLED_BLACK) AmoledBlack
                else CompanionGlassTokens.CanvasBottom
            )
            .onSizeChanged { containerWidthPx = it.width }
            .pointerInput(
                totalPageCount,
                currentPage,
                showReorderSheet,
                activeTweaksSheetCategory,
                isManualOledDimmed,
                tweaks.deck.swipeMode,
                tweaks.deck.swipeHapticsEnabled,
                focusHapticsEnabled
            ) {
                if (totalPageCount <= 1 || showReorderSheet || activeTweaksSheetCategory != null || isManualOledDimmed) {
                    return@pointerInput
                }
                awaitPointerEventScope {
                    var trackingTwoFingers = false
                    var trackingEdgePull = false
                    var startX = 0f
                    var startY = 0f
                    var triggered = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        val widthPx = (containerWidthPx.takeIf { it > 0 } ?: size.width).toFloat()

                        if (pressed.size >= 2) {
                            trackingEdgePull = false
                            val cx = (pressed[0].position.x + pressed[1].position.x) / 2f
                            val cy = (pressed[0].position.y + pressed[1].position.y) / 2f
                            if (!trackingTwoFingers) {
                                trackingTwoFingers = true
                                startX = cx
                                startY = cy
                                triggered = false
                            } else if (!triggered) {
                                val dx = cx - startX
                                val dy = cy - startY
                                val threshold = widthPx * COMPANION_TWO_FINGER_SWIPE_FRACTION
                                if (threshold > 0f && abs(dx) >= threshold && abs(dx) > abs(dy) * 1.15f) {
                                    triggered = true
                                    pressed.forEach { it.consume() }
                                    switchPageByDelta(if (dx < 0f) +1 else -1)
                                }
                            } else {
                                pressed.forEach { it.consume() }
                            }
                        } else if (pressed.size == 1 && tweaks.deck.swipeMode == CompanionSwipeMode.TWO_FINGER_PLUS_EDGE) {
                            trackingTwoFingers = false
                            val p = pressed[0].position
                            if (!trackingEdgePull) {
                                if (p.x <= edgeZonePx || p.x >= (widthPx - edgeZonePx)) {
                                    trackingEdgePull = true
                                    startX = p.x
                                    startY = p.y
                                    triggered = false
                                }
                            } else if (!triggered) {
                                val dx = p.x - startX
                                val dy = p.y - startY
                                val threshold = widthPx * 0.24f
                                if (threshold > 0f && abs(dx) >= threshold && abs(dx) > abs(dy) * 1.35f) {
                                    triggered = true
                                    pressed[0].consume()
                                    switchPageByDelta(if (dx < 0f) +1 else -1)
                                }
                            }
                        } else {
                            trackingTwoFingers = false
                            trackingEdgePull = false
                            triggered = false
                        }
                    }
                }
            }
            .testTag("game_companion_deck")
    ) {
        // Full-bleed atmospheric backdrop
        when (tweaks.deck.backgroundStyle) {
            CompanionBackgroundStyle.BLURRED_ART -> BlurredArtworkBackdrop(
                artModel = backdropModel,
                accentColor = accentColor
            )
            CompanionBackgroundStyle.OBSIDIAN -> BlurredArtworkBackdrop(
                artModel = null,
                accentColor = accentColor
            )
            CompanionBackgroundStyle.AMOLED_BLACK -> Unit
        }

        // Full-Screen Active Widget Viewport (reserves slim 24.dp bottom band for floating page dots)
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = lastSwipeDirection >= 0
                val enter = slideInHorizontally(tween(220)) { width -> if (forward) width / 3 else -width / 3 } + fadeIn(tween(180))
                val exit = slideOutHorizontally(tween(200)) { width -> if (forward) -width / 3 else width / 3 } + fadeOut(tween(160))
                enter togetherWith exit
            },
            label = "companion_fullscreen_page",
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 24.dp)
                .testTag("companion_fullscreen_viewport")
        ) { page ->
            if (page == 0) {
                CompanionHomeTab(
                    game = game,
                    profile = profile,
                    sessionElapsedMs = sessionElapsedMs,
                    deckTweaks = tweaks.deck,
                    showCentiseconds = tweaks.speedrun.showCentiseconds,
                    accentColor = accentColor,
                    isPreviewMode = isPreviewMode,
                    onOpenAddCustomTab = { showReorderSheet = true },
                    onOpenHomeTweaks = { activeTweaksSheetCategory = CompanionSettingsCategory.DECK_HOME },
                    onSleepSecondScreen = { onSetManualOledDimmed(true) },
                    onReturnToKoreDs = if (isPreviewMode) onClosePreview else onReturnToKoreDs
                )
            } else {
                when (customTabs.getOrNull(page - 1)) {
                    GameCompanionWidget.TROPHIES -> CompanionTrophiesWidget(
                        achievements = raAchievements,
                        pinnedIds = profile.pinnedAchievementIds,
                        isRaConfigured = isRaConfigured,
                        isRefreshing = isRaRefreshing,
                        tweaks = tweaks.trophies,
                        accentColor = accentColor,
                        onTogglePin = onTogglePinAchievement,
                        onRefreshNow = onRefreshRaNow,
                        onOpenTweaks = { activeTweaksSheetCategory = CompanionSettingsCategory.TROPHIES },
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.SPEEDRUN -> CompanionSpeedrunWidget(
                        gameId = game.id,
                        gameTitle = game.displayTitle,
                        profile = profile,
                        liveState = speedrunState,
                        tweaks = tweaks.speedrun,
                        shortcutsConfig = shortcutsConfig,
                        isExternalKeyboardConnected = isExternalKeyboardConnected,
                        pendingImportPreview = pendingImportPreview,
                        accentColor = accentColor,
                        onToggleSimpleMode = { enabled ->
                            onUpdateEffectiveTweaks { it.copy(speedrun = it.speedrun.copy(simpleMode = enabled)) }
                        },
                        onToggleHotkeysEnabled = onToggleHotkeysEnabled,
                        onStartRun = onStartSpeedrun,
                        onPauseRun = onPauseSpeedrun,
                        onSplit = onSplitSpeedrun,
                        onSkipSegment = onSkipSpeedrunSegment,
                        onUndoSplit = onUndoSpeedrunSplit,
                        onRequestReset = onRequestResetSpeedrun,
                        onConfirmReset = onConfirmResetSpeedrun,
                        onDismissReset = onDismissResetSpeedrun,
                        onConfirmSavePb = onConfirmSavePb,
                        onDeclineSavePb = onDeclineSavePb,
                        onDismissAutoSavedPb = onDismissAutoSavedPb,
                        onPromoteSimpleLaps = onPromoteSimpleLaps,
                        onUpdateMetadata = onUpdateSpeedrunMetadata,
                        onAddSplit = onAddSpeedrunSplit,
                        onUpdateSplitDetails = onUpdateSpeedrunSplitDetails,
                        onDeleteSplit = onDeleteSpeedrunSplit,
                        onMoveSplit = onMoveSpeedrunSplit,
                        onRequestImportFile = onRequestSpeedrunImportFile,
                        onApplyImportPreview = onApplySpeedrunImportPreview,
                        onDismissImportPreview = onDismissSpeedrunImportPreview,
                        onRequestExportFormat = onRequestSpeedrunExportFormat,
                        onDispatchKeyEvent = onDispatchSpeedrunKeyEvent,
                        onOpenTweaks = { activeTweaksSheetCategory = CompanionSettingsCategory.SPEEDRUN },
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.NOTES -> CompanionNotesWidget(
                        gameId = game.id,
                        notesText = profile.notesText,
                        notePages = profile.notePages,
                        checklist = profile.checklist,
                        sessionElapsedMs = sessionElapsedMs,
                        tweaks = tweaks.notes,
                        accentColor = accentColor,
                        onNotesChanged = onNotesChanged,
                        onAppendSnippet = onAppendNoteSnippet,
                        onAddNotePage = onAddNotePage,
                        onDeleteNotePage = onDeleteNotePage,
                        onUpdateNotePageBody = onUpdateNotePageBody,
                        onAppendNotePageSnippet = onAppendNotePageSnippet,
                        onAddChecklistItem = onAddChecklistItem,
                        onToggleChecklistItem = onToggleChecklistItem,
                        onDeleteChecklistItem = onDeleteChecklistItem,
                        onResetAllChecklist = onResetAllChecklist,
                        onExportNotes = onExportNotes,
                        onOpenTweaks = { activeTweaksSheetCategory = CompanionSettingsCategory.NOTES },
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.QUICK_APPS -> CompanionQuickAppsWidget(
                        pinnedPackages = profile.pinnedAppPackages,
                        recentPackages = recentQuickApps,
                        installedApps = installedApps,
                        tweaks = tweaks.quickApps,
                        accentColor = accentColor,
                        onAddApp = onAddPinnedApp,
                        onRemoveApp = onRemovePinnedApp,
                        onMoveApp = onMovePinnedApp,
                        onLaunchAppOnSecondScreen = onLaunchAppOnSecondScreen,
                        onOpenTweaks = { activeTweaksSheetCategory = CompanionSettingsCategory.QUICK_APPS },
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.WALKTHROUGH -> CompanionWalkthroughWidget(
                        game = game,
                        activeEngine = activeWalkthroughEngine,
                        bookmarks = profile.guideBookmarks,
                        recentQueries = recentWalkthroughQueries,
                        tweaks = tweaks.guides,
                        accentColor = accentColor,
                        onSelectEngine = onSelectWalkthroughEngine,
                        onLaunchUrlOnSecondScreen = onLaunchUrlOnSecondScreen,
                        onRecordSearch = onRecordWalkthroughSearch,
                        onClearSearchHistory = onClearWalkthroughHistory,
                        onAddBookmark = onAddGuideBookmark,
                        onDeleteBookmark = onDeleteGuideBookmark,
                        onOpenTweaks = { activeTweaksSheetCategory = CompanionSettingsCategory.GUIDES },
                        onRequestImeFocus = onRequestImeFocus
                    )

                    GameCompanionWidget.VITALS -> CompanionVitalsWidget(
                        game = game,
                        sessionElapsedMs = sessionElapsedMs,
                        effectiveRomsPath = effectiveRomsPath,
                        isOledDimmed = isManualOledDimmed,
                        tweaks = tweaks.vitals,
                        accentColor = accentColor,
                        onToggleOledDim = { onSetManualOledDimmed(!isManualOledDimmed) },
                        onOpenTweaks = { activeTweaksSheetCategory = CompanionSettingsCategory.VITALS }
                    )

                    null -> Unit
                }
            }
        }

        // Subtle Floating Bottom Page-Dot Mini-Pill (tap to cycle, long-press to customize)
        if (!showReorderSheet && activeTweaksSheetCategory == null && !isManualOledDimmed) {
            Surface(
                shape = CircleShape,
                color = CompanionGlassTokens.SheetBottom.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = {
                            if (totalPageCount > 1) {
                                switchPageByDelta(+1)
                            } else {
                                showReorderSheet = true
                            }
                        },
                        onLongClick = { showReorderSheet = true }
                    )
                    .testTag("companion_bottom_page_indicator")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    repeat(totalPageCount) { idx ->
                        val isActive = idx == currentPage
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 14.dp else 4.dp,
                            animationSpec = tween(180),
                            label = "page_dot_w"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isActive) accentColor else Color.White.copy(alpha = 0.28f),
                            animationSpec = tween(180),
                            label = "page_dot_c"
                        )
                        Box(
                            modifier = Modifier
                                .width(dotWidth)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }

        // Temporary Frosted Drop-Down Page Notification Pill
        AnimatedVisibility(
            visible = isBannerVisible && !showReorderSheet && activeTweaksSheetCategory == null && !isManualOledDimmed,
            enter = slideInVertically(animationSpec = tween(220)) { -it } + fadeIn(tween(180)),
            exit = slideOutVertically(animationSpec = tween(220)) { -it } + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            accentColor.copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    )
                ),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CompanionGlassTokens.SheetTop.copy(alpha = 0.92f),
                                CompanionGlassTokens.SheetBottom.copy(alpha = 0.94f)
                            )
                        ),
                        CircleShape
                    )
                    .clickable { showReorderSheet = true }
                    .testTag("companion_page_dropdown_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(activePageIcon, contentDescription = activePageTitle, tint = accentColor, modifier = Modifier.size(16.dp))
                    Text(
                        text = activePageTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (totalPageCount > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            repeat(totalPageCount) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(if (idx == currentPage) 5.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(if (idx == currentPage) accentColor else Color.White.copy(alpha = 0.25f))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Inline Companion Feedback Toast Pill
        AnimatedVisibility(
            visible = companionNotice != null && !isManualOledDimmed,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SlateElevated.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, accentColor),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onDismissCompanionNotice() }
            ) {
                Text(
                    text = companionNotice.orEmpty(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                )
            }
        }

        // Customize & Reorder Tabs Sheet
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

        // In-Companion Live Widget Tweaks Sheet
        val openTweaksCat = activeTweaksSheetCategory
        if (openTweaksCat != null) {
            CompanionTweaksSheet(
                category = openTweaksCat,
                gameTitle = game.displayTitle,
                isPerGameOverrideEnabled = profile.tweaksOverride != null,
                tweaks = tweaks,
                accentColor = accentColor,
                onSetPerGameOverride = onSetPerGameOverride,
                onUpdateTweaks = onUpdateEffectiveTweaks,
                onResetCategory = onResetTweaksCategory,
                onDismiss = { activeTweaksSheetCategory = null }
            )
        }

        // Ambient OLED Dim Sleep Overlay (3 customizable styles)
        if (isManualOledDimmed) {
            CompanionOledSleepOverlay(
                style = tweaks.deck.oledDimStyle,
                sessionElapsedMs = sessionElapsedMs,
                speedrunState = speedrunState,
                showCentiseconds = tweaks.speedrun.showCentiseconds,
                effectiveRomsPath = effectiveRomsPath,
                onWake = { onSetManualOledDimmed(false) }
            )
        }
    }
    }
}

@Composable
private fun CompanionOledSleepOverlay(
    style: CompanionOledDimStyle,
    sessionElapsedMs: Long,
    speedrunState: SpeedrunLiveState,
    showCentiseconds: Boolean,
    effectiveRomsPath: String,
    onWake: () -> Unit
) {
    val context = LocalContext.current
    var shiftStep by remember { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf(SimpleDateFormat("h:mm a", Locale.US).format(Date())) }
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }

    LaunchedEffect(style) {
        while (true) {
            clockText = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            if (style == CompanionOledDimStyle.MINIMAL_TIMER_BATTERY) {
                val snap = withContext(Dispatchers.IO) { HardwareTelemetryReader.readSnapshot(context, effectiveRomsPath) }
                batteryPct = snap.batteryPercent
                isCharging = snap.isCharging
            }
            shiftStep = (shiftStep + 1) % 6
            delay(15_000L)
        }
    }

    val burnInOffsetX = ((shiftStep % 3) - 1) * 18
    val burnInOffsetY = ((shiftStep / 3) * 24) - 12

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .clickable { onWake() }
            .testTag("companion_oled_sleep_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.offset(x = burnInOffsetX.dp, y = burnInOffsetY.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (style) {
                CompanionOledDimStyle.PITCH_BLACK -> Unit
                CompanionOledDimStyle.FLOATING_CLOCK -> {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Thin,
                            fontSize = 42.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.28f)
                    )
                }
                CompanionOledDimStyle.MINIMAL_TIMER_BATTERY -> {
                    val timerText = if (speedrunState.isRunInProgress) {
                        SpeedrunEngine.formatSignedStopwatch(speedrunState.elapsedMs, showCentiseconds)
                    } else {
                        CompanionProfileRules.formatSessionClock(sessionElapsedMs)
                    }
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Light,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White.copy(alpha = 0.30f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.04f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.24f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$batteryPct% • $clockText",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color.White.copy(alpha = 0.24f)
                            )
                        }
                    }
                }
            }
            Text(
                text = "2nd Screen Sleeping • Tap anywhere to wake",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                color = Color.White.copy(alpha = 0.18f)
            )
        }
    }
}

/**
 * Zero-Scroll Split Dashboard for the In-Game Companion Home tab.
 */
@Composable
private fun CompanionHomeTab(
    game: GameEntity,
    profile: GameCompanionProfile,
    sessionElapsedMs: Long,
    deckTweaks: DeckHomeTweaks,
    showCentiseconds: Boolean,
    accentColor: Color,
    isPreviewMode: Boolean,
    onOpenAddCustomTab: () -> Unit,
    onOpenHomeTweaks: () -> Unit,
    onSleepSecondScreen: () -> Unit,
    onReturnToKoreDs: () -> Unit
) {
    val consoleName = remember(game.consoleSlug) {
        ConsoleCatalog.getBySlug(game.consoleSlug)?.displayName ?: game.consoleSlug.uppercase()
    }
    val trophiesSummary = remember(game.raTotalAchievements, game.raUnlockedSoftcore, game.raUnlockedHardcore) {
        if (game.raTotalAchievements > 0) "${maxOf(game.raUnlockedHardcore, game.raUnlockedSoftcore)}/${game.raTotalAchievements}"
        else "Unlinked"
    }
    val notesCountSummary = remember(profile.notesText, profile.notePages, profile.checklist) {
        val totalPages = (if (profile.notesText.isNotBlank()) 1 else 0) + profile.notePages.size
        val checklistTotal = profile.checklist.size
        val checklistDone = profile.checklist.count { it.isChecked }
        when {
            totalPages > 0 && checklistTotal > 0 -> "$totalPages pg • $checklistDone/$checklistTotal"
            checklistTotal > 0 -> "$checklistDone/$checklistTotal"
            totalPages > 0 -> "$totalPages pg"
            else -> "Empty"
        }
    }
    val spacing = when (deckTweaks.density) {
        CompanionDensity.COMPACT -> 6.dp
        CompanionDensity.COMFORTABLE -> 8.dp
        CompanionDensity.SPACIOUS -> 10.dp
    }
    val horizontalPad = when (deckTweaks.density) {
        CompanionDensity.COMPACT -> 8.dp
        CompanionDensity.COMFORTABLE -> 10.dp
        CompanionDensity.SPACIOUS -> 14.dp
    }
    val statusBadgeText = if (isPreviewMode) "LIVE PREVIEW" else "NOW PLAYING"
    val statusBadgeColor = if (isPreviewMode) HardcoreGold else CloudEmerald

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = horizontalPad, end = horizontalPad, top = 10.dp, bottom = 4.dp)
            .testTag("companion_home_tab"),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Upper Split Dashboard Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left Poster Pane
            if (deckTweaks.boxartStyle != CompanionBoxartStyle.HIDDEN) {
                val artWidth = if (deckTweaks.boxartStyle == CompanionBoxartStyle.HERO) 122.dp else 102.dp
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = CompanionGlassTokens.PanelTop.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f),
                                accentColor.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .width(artWidth)
                        .fillMaxHeight()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!game.boxartUrl.isNullOrBlank()) {
                            val coverCtx = LocalContext.current
                            val coverRequest = remember(game.boxartUrl) {
                                ImageRequest.Builder(coverCtx)
                                    .data(game.boxartUrl)
                                    .size(360, 480)
                                    .crossfade(120)
                                    .build()
                            }
                            AsyncImage(
                                model = coverRequest,
                                contentDescription = "${game.displayTitle} boxart",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(accentColor.copy(alpha = 0.22f), CompanionGlassTokens.CanvasBottom)
                                        )
                                    )
                            ) {
                                Icon(Icons.Default.Home, contentDescription = game.displayTitle, tint = accentColor, modifier = Modifier.size(32.dp))
                            }
                        }

                        // Subtle translucent status pill overlaid at top-start
                        Surface(
                            shape = CircleShape,
                            color = CompanionGlassTokens.DeepScrim.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, statusBadgeColor.copy(alpha = 0.60f)),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                        ) {
                            Text(
                                text = statusBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.4.sp
                                ),
                                color = statusBadgeColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Right Dashboard Pane
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                // Header: Console + Title + Corner Tweaks Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = consoleName.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = accentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (deckTweaks.boxartStyle == CompanionBoxartStyle.HIDDEN) {
                                Surface(
                                    shape = CircleShape,
                                    color = statusBadgeColor.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, statusBadgeColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = statusBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = statusBadgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = game.displayTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 20.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    CompanionIconPillButton(
                        icon = Icons.Default.Tune,
                        contentDescription = "Home & Deck tweaks",
                        tint = TextSecondary,
                        accentColor = accentColor,
                        size = 32.dp,
                        iconSize = 17.dp,
                        onClick = onOpenHomeTweaks,
                        modifier = Modifier.testTag("home_tweaks_button")
                    )
                }

                // Session Clock Hero Card (+ optional inline Session Goal bar)
                if (deckTweaks.showSessionClockTile || deckTweaks.sessionGoalMinutes > 0) {
                    val goalMs = deckTweaks.sessionGoalMinutes * 60_000L
                    val goalProgress = if (goalMs > 0L) (sessionElapsedMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f) else 0f
                    val goalReached = goalMs > 0L && sessionElapsedMs >= goalMs

                    CompanionGlassCard(
                        accentColor = if (goalReached) CloudEmerald else accentColor,
                        borderAccentAlpha = 0.42f,
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SESSION CLOCK",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = TextSecondary
                            )
                            if (deckTweaks.sessionGoalMinutes > 0) {
                                Text(
                                    text = if (goalReached) "Goal Hit!" else "${(goalProgress * 100).toInt()}% of ${deckTweaks.sessionGoalMinutes}m",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (goalReached) CloudEmerald else accentColor
                                )
                            }
                        }
                        if (deckTweaks.showSessionClockTile) {
                            Text(
                                text = CompanionProfileRules.formatSessionClock(sessionElapsedMs),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (goalReached) CloudEmerald else accentColor,
                                maxLines = 1
                            )
                        }
                        if (deckTweaks.sessionGoalMinutes > 0) {
                            CompanionCapsuleProgressBar(
                                progress = goalProgress,
                                accentColor = if (goalReached) CloudEmerald else accentColor,
                                height = 5.dp
                            )
                        }
                    }
                }

                // Balanced 2x2 Stat Grid
                val statTiles = buildList {
                    if (deckTweaks.showPlaytimeTile) add(
                        Triple("Playtime", CompanionProfileRules.formatLifetimePlaytime(game.totalPlayTimeMs + sessionElapsedMs), TextPrimary)
                    )
                    if (deckTweaks.showTrophiesTile) add(
                        Triple("Trophies", trophiesSummary, HardcoreGold)
                    )
                    if (deckTweaks.showPersonalBestTile) add(
                        Triple(
                            "Speedrun PB",
                            profile.speedrunPbMs?.let { CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds) } ?: "No PB",
                            CloudEmerald
                        )
                    )
                    if (deckTweaks.showNotesCountTile) add(
                        Triple("Notes & Tasks", notesCountSummary, ScrapeLavender)
                    )
                }
                statTiles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        pair.forEach { (label, value, color) ->
                            CompanionMetricTile(
                                label = label,
                                value = value,
                                accent = color,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Bottom Slim 36.dp 3-Button Action Dock
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CompanionSlimPill(
                label = "Tabs (${profile.enabledWidgets.size}/$MAX_CUSTOM_COMPANION_TABS)",
                icon = if (profile.canAddMoreTabs) Icons.Default.Add else Icons.Default.Tune,
                selected = true,
                accentColor = accentColor,
                height = 36.dp,
                onClick = onOpenAddCustomTab,
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("companion_home_add_tab_button")
            )
            CompanionSlimPill(
                label = "Sleep",
                icon = Icons.Default.Bedtime,
                accentColor = TextPrimary,
                contentColor = TextPrimary,
                height = 36.dp,
                onClick = onSleepSecondScreen,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("companion_home_sleep_button")
            )
            CompanionSlimPill(
                label = if (isPreviewMode) "Exit Preview" else "Return",
                icon = if (isPreviewMode) Icons.Default.Close else Icons.AutoMirrored.Filled.Reply,
                accentColor = accentColor,
                contentColor = accentColor,
                height = 36.dp,
                onClick = onReturnToKoreDs,
                modifier = Modifier
                    .weight(1f)
                    .testTag("companion_home_return_button")
            )
        }
    }
}
