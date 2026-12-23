package com.example.ui.dualscreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.ScrapeProgress
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.components.formatBytes
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Zero-Scroll Obsidian Telemetry HUD for ROM Storage Volume, Live Downloads, and Artwork Scraping.
 */
@Composable
fun DownloadsCompanionView(
    downloads: List<RommDownloadTask>,
    scrapeProgress: ScrapeProgress,
    telemetry: HardwareTelemetrySnapshot,
    totalRomBytes: Long,
    modifier: Modifier = Modifier
) {
    val activeDownloads = downloads.filter {
        it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("companion_downloads_view")
    ) {
        BlurredArtworkBackdrop(artModel = null, accentColor = SoftcoreSky)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Storage Volume Gauge Card with thick capsule bar
            CompanionGlassCard(
                accentColor = SoftcoreSky,
                borderAccentAlpha = 0.36f,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_downloads_storage_gauge")
            ) {
                CompanionSectionLabel(
                    text = "Storage Volume",
                    accent = SoftcoreSky,
                    icon = Icons.Default.Storage,
                    trailing = {
                        Text(
                            text = telemetry.storagePathLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = if (telemetry.storageFreeBytes > 0L) {
                            "${formatBytes(telemetry.storageFreeBytes)} free"
                        } else {
                            "Storage ready"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White
                    )
                    if (telemetry.storageTotalBytes > 0L) {
                        Text(
                            text = "${(telemetry.storageUsedFraction * 100).toInt()}% of ${formatBytes(telemetry.storageTotalBytes)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextSecondary
                        )
                    }
                }

                CompanionCapsuleProgressBar(
                    progress = telemetry.storageUsedFraction,
                    accentColor = SoftcoreSky,
                    height = 10.dp
                )

                if (totalRomBytes > 0L) {
                    Text(
                        text = "Indexed ROM library: ${formatBytes(totalRomBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                        color = TextSecondary
                    )
                }
            }

            // Active RomM Download Telemetry (up to 3 rows, zero scroll)
            if (activeDownloads.isNotEmpty()) {
                CompanionGlassCard(
                    accentColor = CloudEmerald,
                    borderAccentAlpha = 0.36f,
                    contentPadding = PaddingValues(11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompanionSectionLabel(
                        text = "Live Downloads (${activeDownloads.size})",
                        accent = CloudEmerald,
                        icon = Icons.Default.CloudDownload
                    )

                    activeDownloads.take(3).forEach { task ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (task.status == DownloadStatus.DOWNLOADING) {
                                        "${(task.progressFraction * 100).toInt()}%"
                                    } else "Queued",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = CloudEmerald
                                )
                            }
                            if (task.status == DownloadStatus.DOWNLOADING) {
                                CompanionCapsuleProgressBar(
                                    progress = task.progressFraction,
                                    accentColor = CloudEmerald,
                                    height = 7.dp
                                )
                            }
                        }
                    }
                    if (activeDownloads.size > 3) {
                        Text(
                            text = "+${activeDownloads.size - 3} more queued",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = TextMuted
                        )
                    }
                }
            }

            // Live Artwork Scraper or Idle Card filling remaining vertical space cleanly
            if (scrapeProgress.isScraping && scrapeProgress.total > 0) {
                val fraction = (scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat()).coerceIn(0f, 1f)
                CompanionGlassCard(
                    accentColor = ScrapeLavender,
                    borderAccentAlpha = 0.38f,
                    contentPadding = PaddingValues(11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompanionSectionLabel(
                        text = "Artwork Scraper",
                        accent = ScrapeLavender,
                        icon = Icons.Default.ImageSearch,
                        trailing = {
                            Text(
                                text = "${scrapeProgress.completed}/${scrapeProgress.total} • ${scrapeProgress.hits} hit",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = ScrapeLavender
                            )
                        }
                    )
                    Text(
                        text = scrapeProgress.currentTitle.ifBlank { "Scanning artwork…" },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CompanionCapsuleProgressBar(
                        progress = fraction,
                        accentColor = ScrapeLavender,
                        height = 7.dp
                    )
                }
            } else if (activeDownloads.isEmpty()) {
                CompanionGlassCard(
                    accentColor = SoftcoreSky,
                    borderAccentAlpha = 0.16f,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "No Active Transfers",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Queued RomM downloads and background artwork scraping progress appear live here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
