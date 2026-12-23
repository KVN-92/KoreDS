package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.ScrapeProgress
import com.example.data.remote.UpdateCheckState
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ScrapeLavender

/**
 * Progress representation for an individual ambient edge progress line.
 */
@Immutable
sealed class EdgeBarProgress {
    data object Hidden : EdgeBarProgress()
    data object Indeterminate : EdgeBarProgress()
    data class Determinate(val fraction: Float) : EdgeBarProgress()

    val isVisible: Boolean
        get() = this !is Hidden
}

/**
 * Immutable snapshot driving the primary screen's top (cyan) and bottom (green + light purple)
 * edge-to-edge ambient progress lines.
 */
@Immutable
data class PrimaryEdgeProgressState(
    val topSystemBar: EdgeBarProgress = EdgeBarProgress.Hidden,
    val bottomDownloadBar: EdgeBarProgress = EdgeBarProgress.Hidden,
    val bottomScrapeBar: EdgeBarProgress = EdgeBarProgress.Hidden
) {
    val hasAnyActive: Boolean
        get() = topSystemBar.isVisible || bottomDownloadBar.isVisible || bottomScrapeBar.isVisible
}

/**
 * Pure, unit-testable resolver mapping live background activity into ambient edge progress bars:
 * - Top Cyan: APK update download (determinate when size known), GitHub update check, or library scan
 * - Bottom Green: RomM game download (active or queued)
 * - Bottom Light Purple: Libretro artwork scraping
 */
object PrimaryEdgeProgressResolver {

    fun resolve(
        isScanning: Boolean,
        scrapeProgress: ScrapeProgress,
        downloads: List<RommDownloadTask>,
        updateCheckState: UpdateCheckState,
        apkDownloadState: ApkUpdateDownloadState
    ): PrimaryEdgeProgressState {
        val topSystemBar = when {
            apkDownloadState is ApkUpdateDownloadState.Downloading -> {
                if (apkDownloadState.totalBytes > 0L) {
                    EdgeBarProgress.Determinate(apkDownloadState.progressFraction.coerceIn(0f, 1f))
                } else {
                    EdgeBarProgress.Indeterminate
                }
            }
            updateCheckState is UpdateCheckState.Checking || isScanning -> EdgeBarProgress.Indeterminate
            else -> EdgeBarProgress.Hidden
        }

        val activeDownload = downloads.firstOrNull { it.status == DownloadStatus.DOWNLOADING }
        val queuedDownload = if (activeDownload == null) {
            downloads.firstOrNull { it.status == DownloadStatus.QUEUED }
        } else {
            null
        }
        val bottomDownloadBar = when {
            activeDownload != null -> {
                if (activeDownload.totalBytes > 0L) {
                    EdgeBarProgress.Determinate(activeDownload.progressFraction.coerceIn(0f, 1f))
                } else {
                    EdgeBarProgress.Indeterminate
                }
            }
            queuedDownload != null -> EdgeBarProgress.Indeterminate
            else -> EdgeBarProgress.Hidden
        }

        val bottomScrapeBar = when {
            scrapeProgress.isScraping && scrapeProgress.total > 0 -> {
                val frac = (scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat())
                    .coerceIn(0f, 1f)
                EdgeBarProgress.Determinate(frac)
            }
            scrapeProgress.isScraping -> EdgeBarProgress.Indeterminate
            else -> EdgeBarProgress.Hidden
        }

        return PrimaryEdgeProgressState(
            topSystemBar = topSystemBar,
            bottomDownloadBar = bottomDownloadBar,
            bottomScrapeBar = bottomScrapeBar
        )
    }
}

private enum class GlowDirection {
    DOWNWARD,
    UPWARD
}

/**
 * Non-interactive, strictly non-focusable edge-to-edge AMOLED ambient progress overlay
 * anchored to the top and bottom borders of the primary KoreDS screen.
 */
@Composable
fun PrimaryEdgeProgressOverlay(
    state: PrimaryEdgeProgressState,
    insets: WindowInsets,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(insets)
            .focusProperties { canFocus = false }
    ) {
        // TOP EDGE: Cyan (App Updates & Library Scanning)
        AnimatedVisibility(
            visible = state.topSystemBar.isVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(280)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .focusProperties { canFocus = false }
        ) {
            AmbientEdgeProgressLine(
                progress = state.topSystemBar,
                color = KoreCyan,
                glowDirection = GlowDirection.DOWNWARD,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("primary_top_edge_progress_bar")
            )
        }

        // BOTTOM EDGE: Stacked Light Purple (Artwork Scraping) above Green (Game Download)
        AnimatedVisibility(
            visible = state.bottomDownloadBar.isVisible || state.bottomScrapeBar.isVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(280)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .focusProperties { canFocus = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties { canFocus = false },
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                AnimatedVisibility(
                    visible = state.bottomScrapeBar.isVisible,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(260))
                ) {
                    AmbientEdgeProgressLine(
                        progress = state.bottomScrapeBar,
                        color = ScrapeLavender,
                        glowDirection = GlowDirection.UPWARD,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("primary_bottom_scrape_edge_bar")
                    )
                }

                AnimatedVisibility(
                    visible = state.bottomDownloadBar.isVisible,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(260))
                ) {
                    AmbientEdgeProgressLine(
                        progress = state.bottomDownloadBar,
                        color = CloudEmerald,
                        glowDirection = GlowDirection.UPWARD,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("primary_bottom_download_edge_bar")
                    )
                }
            }
        }
    }
}

/**
 * Renders a razor-thin 2.5dp AMOLED luminous line with a 6dp directional glow bloom.
 * - Determinate: smooth left-to-right fill with a subtle bright leading spark.
 * - Indeterminate: sleek continuous luminous comet sweeping left-to-right.
 */
@Composable
private fun AmbientEdgeProgressLine(
    progress: EdgeBarProgress,
    color: Color,
    glowDirection: GlowDirection,
    modifier: Modifier = Modifier
) {
    val lineHeightDp = 2.5.dp
    val glowHeightDp = 6.dp
    val totalHeightDp = lineHeightDp + glowHeightDp

    val targetFraction = (progress as? EdgeBarProgress.Determinate)?.fraction ?: 0f
    val animatedFractionState = animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "edge_bar_determinate_fraction"
    )

    val sweepProgressState: androidx.compose.runtime.State<Float>? = if (progress is EdgeBarProgress.Indeterminate) {
        val transition = rememberInfiniteTransition(label = "edge_bar_indeterminate_sweep")
        transition.animateFloat(
            initialValue = -0.32f,
            targetValue = 1.32f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "edge_bar_sweep_offset"
        )
    } else {
        null
    }

    Canvas(
        modifier = modifier
            .height(totalHeightDp)
            .focusProperties { canFocus = false }
    ) {
        val linePx = lineHeightDp.toPx()
        val glowPx = glowHeightDp.toPx()
        val lineTopY = if (glowDirection == GlowDirection.DOWNWARD) 0f else size.height - linePx
        val glowTopY = if (glowDirection == GlowDirection.DOWNWARD) linePx else 0f

        // Ultra-subtle full-width base hairline track for AMOLED edge grounding
        drawRect(
            color = color.copy(alpha = 0.12f),
            topLeft = Offset(0f, lineTopY),
            size = Size(size.width, linePx)
        )

        when (progress) {
            is EdgeBarProgress.Determinate -> {
                val animatedFraction = animatedFractionState.value
                val fillWidth = (size.width * animatedFraction.coerceIn(0f, 1f))
                if (fillWidth > 0.5f) {
                    // Subtle AMOLED directional glow halo
                    val glowColors = if (glowDirection == GlowDirection.DOWNWARD) {
                        listOf(color.copy(alpha = 0.34f), Color.Transparent)
                    } else {
                        listOf(Color.Transparent, color.copy(alpha = 0.34f))
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = glowColors,
                            startY = glowTopY,
                            endY = glowTopY + glowPx
                        ),
                        topLeft = Offset(0f, glowTopY),
                        size = Size(fillWidth, glowPx)
                    )

                    // Crisp 2.5dp neon progress line
                    drawRect(
                        color = color,
                        topLeft = Offset(0f, lineTopY),
                        size = Size(fillWidth, linePx)
                    )

                    // Luminous leading edge highlight when in progress
                    if (animatedFraction in 0.01f..0.995f) {
                        val tipWidth = 18.dp.toPx().coerceAtMost(fillWidth)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(color, Color.White.copy(alpha = 0.85f)),
                                startX = (fillWidth - tipWidth).coerceAtLeast(0f),
                                endX = fillWidth
                            ),
                            topLeft = Offset((fillWidth - tipWidth).coerceAtLeast(0f), lineTopY),
                            size = Size(tipWidth, linePx)
                        )
                    }
                }
            }

            EdgeBarProgress.Indeterminate -> {
                val sweepProgress = sweepProgressState?.value ?: 0f
                val cometWidth = size.width * 0.34f
                val startX = (sweepProgress * size.width) - (cometWidth * 0.5f)
                val clampedStart = startX.coerceIn(0f, size.width)
                val clampedEnd = (startX + cometWidth).coerceIn(0f, size.width)
                val drawnWidth = clampedEnd - clampedStart
                if (drawnWidth > 0.5f) {
                    val glowColors = if (glowDirection == GlowDirection.DOWNWARD) {
                        listOf(color.copy(alpha = 0.32f), Color.Transparent)
                    } else {
                        listOf(Color.Transparent, color.copy(alpha = 0.32f))
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = glowColors,
                            startY = glowTopY,
                            endY = glowTopY + glowPx
                        ),
                        topLeft = Offset(clampedStart, glowTopY),
                        size = Size(drawnWidth, glowPx)
                    )

                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                color.copy(alpha = 0f),
                                color.copy(alpha = 0.95f),
                                Color.White.copy(alpha = 0.8f),
                                color.copy(alpha = 0f)
                            ),
                            startX = startX,
                            endX = startX + cometWidth
                        ),
                        topLeft = Offset(clampedStart, lineTopY),
                        size = Size(drawnWidth, linePx)
                    )
                }
            }

            EdgeBarProgress.Hidden -> Unit
        }
    }
}
