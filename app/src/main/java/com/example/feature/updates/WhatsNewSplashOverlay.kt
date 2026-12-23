package com.example.feature.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.feature.shell.GridNavEvent
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.components.KoreConsoleTokens
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Full-screen post-update "What's New" splash modal shown once when KoreDS opens after
 * updating to a newer version. Supports touch scrolling and full controller navigation
 * (D-pad / stick scroll + Confirm or Back to dismiss).
 */
@Composable
fun WhatsNewSplashOverlay(
    content: WhatsNewSplashContent,
    isControllerMode: Boolean,
    onDismiss: () -> Unit,
    navEvents: SharedFlow<GridNavEvent> = MutableSharedFlow(),
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {
        onDismiss()
    }

    val osAccent = LocalKoreOsTheme.current.accent
    val scrollState = rememberScrollState()

    LaunchedEffect(navEvents) {
        navEvents.collect { event ->
            when (event) {
                GridNavEvent.MOVE_DOWN -> {
                    scrollState.animateScrollTo((scrollState.value + 160).coerceAtMost(scrollState.maxValue))
                }
                GridNavEvent.MOVE_UP -> {
                    scrollState.animateScrollTo((scrollState.value - 160).coerceAtLeast(0))
                }
                GridNavEvent.PAGE_DOWN -> {
                    scrollState.animateScrollTo((scrollState.value + 360).coerceAtMost(scrollState.maxValue))
                }
                GridNavEvent.PAGE_UP -> {
                    scrollState.animateScrollTo((scrollState.value - 360).coerceAtLeast(0))
                }
                GridNavEvent.CONFIRM -> {
                    onDismiss()
                }
                else -> Unit
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        KoreConsoleTokens.CanvasTop,
                        KoreConsoleTokens.CanvasBottom
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            osAccent.copy(alpha = 0.22f),
                            CloudEmerald.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.maxDimension * 0.65f
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.5f, 0f)
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp)
            .testTag("whats_new_splash_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top celebratory header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = KoreConsoleTokens.GlassTop.copy(alpha = 0.85f),
                    border = BorderStroke(1.5.dp, osAccent.copy(alpha = 0.55f)),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = osAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.whats_new_kicker),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = osAccent
                    )
                    Text(
                        text = "Updated to ${content.versionLabel}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("whats_new_version_title")
                    )
                    if (content.releaseTitle.isNotBlank() &&
                        !content.releaseTitle.equals("KoreDS ${content.versionLabel}", ignoreCase = true)
                    ) {
                        Text(
                            text = content.releaseTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = KoreConsoleTokens.GlassTop.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (content.isFromCachedRelease) "Release Notes" else "Highlights",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CloudEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Scrollable changelog highlights
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .testTag("whats_new_changes_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                content.items.forEachIndexed { idx, item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.76f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(8.dp)
                                    .background(
                                        color = if (idx % 2 == 0) osAccent else CloudEmerald,
                                        shape = CircleShape
                                    )
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (item.title.isNotBlank()) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = item.detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (item.title.isNotBlank()) TextSecondary else TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Dismiss action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isControllerMode) {
                    Text(
                        text = "D-Pad: Scroll  •  Confirm / Back: Dismiss",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = osAccent,
                        contentColor = ObsidianDeck
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .widthIn(min = 180.dp)
                        .testTag("whats_new_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.whats_new_dismiss_button),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}
