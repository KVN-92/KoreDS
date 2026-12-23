package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.GridDensity
import com.example.feature.shell.GridNavEvent
import com.example.ui.theme.LocalKoreOsTheme
import kotlinx.coroutines.delay

enum class KoreGridArchetype {
    /** Landscape-oriented console & cloud platform cards (Cozy baseline 4×3 on AYN Thor, capped 5×3). */
    CONSOLE_CARD,

    /** Tall box-art game posters & cloud ROM cards (Cozy baseline 5×2 on AYN Thor, capped 6×3). */
    GAME_POSTER,

    /** Compact Android application icon tiles (Cozy baseline 6×3 on AYN Thor, capped 7×4). */
    APP_TILE
}

@Immutable
data class KorePagedGridSpec(
    val columns: Int,
    val rows: Int,
    val cardWidth: Dp,
    val cardHeight: Dp,
    val spacing: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val stageWidth: Dp,
    val stageHeight: Dp
) {
    val pageSize: Int
        get() = (columns * rows).coerceAtLeast(1)
}

private data class ArchetypeMetrics(
    val idealW: Dp,
    val idealH: Dp,
    val baseSpacing: Dp,
    val maxCols: Int,
    val maxRows: Int,
    val minColWidthThreshold: Dp,
    val minTwoRowHeight: Dp?,
    val maxCardW: Dp,
    val maxCardH: Dp,
    val maxAspect: Float
)

/**
 * Unified scalable exact-fit grid geometry engine powering Consoles, Games, Android Apps,
 * and Cloud Library (Platforms & ROMs). Guarantees zero partial-row vertical cutoffs,
 * reserves perimeter padding for outside-only focus halos, applies [GridDensity] as a
 * gentle ±1 modifier, and caps density + card proportions on large tablets/monitors so
 * stages center cleanly instead of stretching into wide pancakes.
 */
fun computeScalablePagedGridSpec(
    availableWidth: Dp,
    availableHeight: Dp,
    archetype: KoreGridArchetype,
    gridDensity: GridDensity
): KorePagedGridSpec {
    val hPadding = 12.dp
    val vPadding = 10.dp

    val metrics = when (archetype) {
        KoreGridArchetype.CONSOLE_CARD -> ArchetypeMetrics(
            idealW = 182.dp,
            idealH = 116.dp,
            baseSpacing = 10.dp,
            maxCols = 5,
            maxRows = 3,
            minColWidthThreshold = 300.dp,
            minTwoRowHeight = null,
            maxCardW = 248.dp,
            maxCardH = 196.dp,
            maxAspect = 2.0f
        )
        KoreGridArchetype.GAME_POSTER -> ArchetypeMetrics(
            idealW = 148.dp,
            idealH = 172.dp,
            baseSpacing = 10.dp,
            maxCols = 6,
            maxRows = 3,
            minColWidthThreshold = 280.dp,
            minTwoRowHeight = null,
            maxCardW = 188.dp,
            maxCardH = 244.dp,
            maxAspect = 1.15f
        )
        KoreGridArchetype.APP_TILE -> ArchetypeMetrics(
            idealW = 124.dp,
            idealH = 104.dp,
            baseSpacing = 9.dp,
            maxCols = 7,
            maxRows = 4,
            minColWidthThreshold = 260.dp,
            minTwoRowHeight = 200.dp,
            maxCardW = 156.dp,
            maxCardH = 134.dp,
            maxAspect = 1.55f
        )
    }

    val densityScale = when (gridDensity) {
        GridDensity.COMPACT -> 0.84f
        GridDensity.COZY -> 1.00f
        GridDensity.SPACIOUS -> 1.18f
    }
    val spacingDelta = when (gridDensity) {
        GridDensity.COMPACT -> (-1).dp
        GridDensity.COZY -> 0.dp
        GridDensity.SPACIOUS -> 2.dp
    }
    val spacing = (metrics.baseSpacing + spacingDelta).coerceIn(8.dp, 14.dp)

    val safeW = (availableWidth - hPadding * 2).coerceAtLeast(140.dp)
    val safeH = (availableHeight - vPadding * 2).coerceAtLeast(100.dp)

    val minCols = if (safeW >= metrics.minColWidthThreshold) 2 else 1
    val minRows = if (metrics.minTwoRowHeight != null && safeH >= metrics.minTwoRowHeight) 2 else 1

    val scaledW = metrics.idealW * densityScale
    val scaledH = metrics.idealH * densityScale

    val columns = ((safeW + spacing) / (scaledW + spacing))
        .toInt()
        .coerceIn(minCols, metrics.maxCols)
    val rows = ((safeH + spacing) / (scaledH + spacing))
        .toInt()
        .coerceIn(minRows, metrics.maxRows)

    val rawCardH = ((safeH - spacing * (rows - 1)) / rows.toFloat()).coerceAtLeast(48.dp)
    val cardHeight = rawCardH.coerceAtMost(metrics.maxCardH)

    val rawCardW = ((safeW - spacing * (columns - 1)) / columns.toFloat()).coerceAtLeast(56.dp)
    val aspectMaxW = (cardHeight * metrics.maxAspect).coerceAtMost(metrics.maxCardW)
    val cardWidth = rawCardW.coerceAtMost(aspectMaxW)

    val stageWidth = (cardWidth * columns + spacing * (columns - 1)).coerceAtMost(safeW)
    val stageHeight = (cardHeight * rows + spacing * (rows - 1)).coerceAtMost(safeH)

    return KorePagedGridSpec(
        columns = columns,
        rows = rows,
        cardWidth = cardWidth,
        cardHeight = cardHeight,
        spacing = spacing,
        horizontalPadding = hPadding,
        verticalPadding = vPadding,
        stageWidth = stageWidth,
        stageHeight = stageHeight
    )
}

/**
 * Pure vertical full-page snap navigation math shared across Consoles, Games, Android Apps,
 * and Cloud Library grids. Left/Right stay row-locked; Up/Down preserve the active column
 * across vertical page boundaries.
 */
object KorePagedGridMath {
    fun pageCount(totalItems: Int, pageSize: Int): Int {
        if (totalItems <= 0) return 1
        val safePageSize = pageSize.coerceAtLeast(1)
        return (totalItems + safePageSize - 1) / safePageSize
    }

    fun pageOf(index: Int, pageSize: Int): Int {
        return index.coerceAtLeast(0) / pageSize.coerceAtLeast(1)
    }

    fun moveVerticalPagedFocus(
        currentIndex: Int,
        totalItems: Int,
        columns: Int,
        rows: Int,
        event: GridNavEvent
    ): Int {
        if (totalItems <= 0) return 0
        val cols = columns.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val pageSize = (cols * safeRows).coerceAtLeast(1)
        val last = totalItems - 1
        val cur = currentIndex.coerceIn(0, last)
        val totalPages = pageCount(totalItems, pageSize)
        val page = cur / pageSize
        val localIdx = cur - page * pageSize
        val localRow = localIdx / cols
        val localCol = localIdx % cols

        return when (event) {
            GridNavEvent.CONFIRM -> cur

            GridNavEvent.MOVE_LEFT -> {
                if (localCol > 0) cur - 1 else cur
            }

            GridNavEvent.MOVE_RIGHT -> {
                if (localCol < cols - 1 && cur < last) cur + 1 else cur
            }

            GridNavEvent.MOVE_UP -> {
                if (localRow > 0) {
                    (cur - cols).coerceAtLeast(0)
                } else if (page > 0) {
                    ((page - 1) * pageSize + (safeRows - 1) * cols + localCol).coerceAtMost(last)
                } else {
                    cur
                }
            }

            GridNavEvent.MOVE_DOWN -> {
                if (localRow < safeRows - 1) {
                    val directDown = cur + cols
                    if (directDown <= last) {
                        directDown
                    } else if ((cur / cols) < (last / cols)) {
                        last
                    } else {
                        cur
                    }
                } else if (page < totalPages - 1) {
                    ((page + 1) * pageSize + localCol).coerceAtMost(last)
                } else {
                    cur
                }
            }

            GridNavEvent.PAGE_UP -> {
                if (page > 0) {
                    ((page - 1) * pageSize + localIdx).coerceAtMost(last)
                } else {
                    cur
                }
            }

            GridNavEvent.PAGE_DOWN -> {
                if (page < totalPages - 1) {
                    ((page + 1) * pageSize + localIdx).coerceAtMost(last)
                } else {
                    cur
                }
            }
        }
    }
}

/**
 * Shared vertical full-page snap grid container with smooth [VerticalPager] transitions,
 * natural aspect-ratio stage centering, partial-last-page slot alignment, and a thin
 * auto-fading vertical scroll track on the right edge (hidden on single-page grids and at rest).
 */
@Composable
fun <T> KoreVerticalPagedGrid(
    items: List<T>,
    spec: KorePagedGridSpec,
    activePage: Int,
    onPageSwiped: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    reduceMotion: Boolean = LocalKoreOsTheme.current.reduceMotion,
    itemContent: @Composable (globalIndex: Int, item: T, cardWidth: Dp, cardHeight: Dp) -> Unit
) {
    if (items.isEmpty()) return

    val totalPages = KorePagedGridMath.pageCount(items.size, spec.pageSize)
    val safePage = activePage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = safePage,
        pageCount = { totalPages }
    )

    var lastSyncedPage by remember { mutableIntStateOf(safePage) }
    val latestActivePage by rememberUpdatedState(safePage)
    val latestOnPageSwiped by rememberUpdatedState(onPageSwiped)

    LaunchedEffect(safePage, totalPages) {
        lastSyncedPage = safePage
        if (pagerState.currentPage != safePage) {
            if (reduceMotion) {
                pagerState.scrollToPage(safePage)
            } else {
                pagerState.animateScrollToPage(safePage)
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { settled ->
            if (settled != lastSyncedPage && settled != latestActivePage) {
                lastSyncedPage = settled
                latestOnPageSwiped(settled)
            }
        }
    }

    Box(modifier = modifier) {
        VerticalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            val pageStart = pageIndex * spec.pageSize
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = spec.horizontalPadding,
                        vertical = spec.verticalPadding
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(spec.stageWidth)
                        .height(spec.stageHeight),
                    verticalArrangement = Arrangement.spacedBy(spec.spacing)
                ) {
                    for (rowIdx in 0 until spec.rows) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(spec.cardHeight),
                            horizontalArrangement = Arrangement.spacedBy(spec.spacing)
                        ) {
                            for (colIdx in 0 until spec.columns) {
                                val globalIndex = pageStart + rowIdx * spec.columns + colIdx
                                if (globalIndex < items.size) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        itemContent(
                                            globalIndex,
                                            items[globalIndex],
                                            spec.cardWidth,
                                            spec.cardHeight
                                        )
                                    }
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

        if (totalPages > 1) {
            KoreAutoFadingPageTrack(
                totalPages = totalPages,
                currentPage = pagerState.currentPage,
                pageOffsetFraction = { pagerState.currentPageOffsetFraction },
                isScrollInProgress = pagerState.isScrollInProgress,
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 3.dp, top = 18.dp, bottom = 18.dp)
                    .testTag("kore_vertical_page_track")
            )
        }
    }
}

@Composable
private fun KoreAutoFadingPageTrack(
    totalPages: Int,
    currentPage: Int,
    pageOffsetFraction: () -> Float,
    isScrollInProgress: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var trackVisible by remember { mutableStateOf(false) }
    var hasRenderedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(currentPage, isScrollInProgress, totalPages) {
        if (totalPages <= 1) {
            trackVisible = false
            return@LaunchedEffect
        }
        if (!hasRenderedOnce && !isScrollInProgress) {
            hasRenderedOnce = true
            return@LaunchedEffect
        }
        hasRenderedOnce = true
        trackVisible = true
        if (!isScrollInProgress) {
            delay(1_200L)
            trackVisible = false
        }
    }

    val trackAlpha by animateFloatAsState(
        targetValue = if (trackVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (trackVisible) 120 else 420),
        label = "kore_page_track_alpha"
    )

    Box(
        modifier = modifier
            .width(4.dp)
            .fillMaxHeight()
            .alpha(trackAlpha)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        val thumbFraction = (1f / totalPages.toFloat()).coerceIn(0.14f, 0.72f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(thumbFraction)
                .graphicsLayer {
                    val maxPageIdx = (totalPages - 1).coerceAtLeast(1).toFloat()
                    val progress = (currentPage + pageOffsetFraction()).coerceIn(0f, maxPageIdx) / maxPageIdx
                    val travelPx = (size.height / thumbFraction - size.height).coerceAtLeast(0f)
                    translationY = travelPx * progress
                }
                .clip(CircleShape)
                .background(accentColor)
        )
    }
}
