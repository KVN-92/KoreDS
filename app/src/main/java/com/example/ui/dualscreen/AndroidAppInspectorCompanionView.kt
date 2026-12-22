package com.example.ui.dualscreen

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.feature.androidapps.rememberAndroidAppVersion
import com.example.system.PlaytimeTracker
import com.example.ui.components.formatLastPlayed
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan

/**
 * 2nd-screen touch companion inspector displayed whenever the user's cursor highlights
 * an Android application on either the dedicated `Android` page or `Home -> Pinned Apps`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AndroidAppInspectorCompanionView(
    app: InstalledAppInfo?,
    pinnedGame: GameEntity?,
    isHidden: Boolean,
    onLaunch: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val packageName = app?.packageName ?: pinnedGame?.filePath.orEmpty()
    val displayTitle = pinnedGame?.displayTitle ?: app?.label ?: "Android Applications"
    val iconBitmap = rememberAndroidAppIcon(packageName)
    val versionLabel = rememberAndroidAppVersion(packageName)
    val isPinned = pinnedGame != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("companion_android_inspector_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (packageName.isBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Android App Deck",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Highlight any Android app on the top screen to inspect playtime, pin favorites to Home, or open system App Info.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = displayTitle,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = KoreCyan.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.6f)),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Android,
                                        contentDescription = null,
                                        tint = KoreCyan,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (versionLabel.isNotBlank()) {
                                Text(
                                    text = "Version $versionLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KoreCyan
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val playTimeStr = PlaytimeTracker.formatPlayTime(pinnedGame?.totalPlayTimeMs ?: 0L)
                            .ifBlank { "0m" }
                        val launches = pinnedGame?.launchCount ?: 0
                        InspectorMetricTile(
                            label = "PLAYTIME",
                            value = playTimeStr,
                            accent = CloudEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        InspectorMetricTile(
                            label = "LAUNCHES",
                            value = "${launches}x",
                            accent = KoreCyan,
                            modifier = Modifier.weight(1f)
                        )
                        InspectorMetricTile(
                            label = "LAST PLAYED",
                            value = formatLastPlayed(pinnedGame?.lastPlayedAt),
                            accent = HardcoreGold,
                            modifier = Modifier.weight(1.3f)
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onLaunch,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .focusProperties { canFocus = false }
                                .testTag("companion_android_launch_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch")
                        }

                        FilledTonalButton(
                            onClick = onTogglePin,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .focusProperties { canFocus = false }
                                .testTag("companion_android_pin_button")
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPinned) "Unpin from Home" else "Pin to Home")
                        }

                        OutlinedButton(
                            onClick = onToggleHidden,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .focusProperties { canFocus = false }
                                .testTag("companion_android_hide_button")
                        ) {
                            Icon(
                                imageVector = if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isHidden) "Unhide" else "Hide App")
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        "package:$packageName".toUri()
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .focusProperties { canFocus = false }
                                .testTag("companion_android_app_info_button")
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("App Info")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
