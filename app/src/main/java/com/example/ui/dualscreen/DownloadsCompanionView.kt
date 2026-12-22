package com.example.ui.dualscreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.ScrapeProgress
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.components.formatBytes
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky

/**
 * Pure Storage Volume Gauge & Active Transfer / Artwork Scrape Telemetry Inspector.
 * Removes duplicate counter pills, Clear History, Check Updates, and Scrape buttons
 * that already live on the primary Downloads screen and its controller shortcuts.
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("companion_downloads_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ROM Volume Storage Gauge
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, SoftcoreSky.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_downloads_storage_gauge")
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = null,
                            tint = SoftcoreSky,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "STORAGE VOLUME",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = SoftcoreSky
                        )
                    }
                    Text(
                        text = telemetry.storagePathLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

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
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    if (telemetry.storageTotalBytes > 0L) {
                        Text(
                            text = "${(telemetry.storageUsedFraction * 100).toInt()}% used of ${formatBytes(telemetry.storageTotalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { telemetry.storageUsedFraction },
                    color = SoftcoreSky,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                )

                if (totalRomBytes > 0L) {
                    Text(
                        text = "Indexed ROM library occupies ${formatBytes(totalRomBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Active RomM Download Telemetry
        if (activeDownloads.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = CloudEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "LIVE DOWNLOAD TELEMETRY (${activeDownloads.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CloudEmerald
                        )
                    }

                    activeDownloads.take(4).forEach { task ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (task.status == DownloadStatus.DOWNLOADING) {
                                        "${(task.progressFraction * 100).toInt()}%"
                                    } else {
                                        "Queued"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CloudEmerald
                                )
                            }
                            if (task.status == DownloadStatus.DOWNLOADING) {
                                LinearProgressIndicator(
                                    progress = { task.progressFraction },
                                    color = CloudEmerald,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Artwork Scrape Telemetry
        if (scrapeProgress.isScraping && scrapeProgress.total > 0) {
            val fraction = (scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat()).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, ScrapeLavender.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = null,
                                tint = ScrapeLavender,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "ARTWORK SCRAPER",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ScrapeLavender
                            )
                        }
                        Text(
                            text = "${scrapeProgress.completed}/${scrapeProgress.total} • ${scrapeProgress.hits} matched",
                            style = MaterialTheme.typography.labelSmall,
                            color = ScrapeLavender
                        )
                    }
                    Text(
                        text = scrapeProgress.currentTitle.ifBlank { "Scanning artwork…" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = ScrapeLavender,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else if (activeDownloads.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "No Active Transfers",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    Text(
                        text = "Queued RomM downloads and background artwork scraping progress appear live here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
