package com.example.ui.dualscreen

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.feature.androidapps.rememberAndroidAppVersion
import com.example.system.PlaytimeTracker
import com.example.ui.components.formatLastPlayed
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Zero-Scroll atmospheric Android App Inspector for the 2nd screen.
 */
@Composable
fun AndroidAppInspectorCompanionView(
    app: InstalledAppInfo?,
    pinnedGame: GameEntity?,
    isHidden: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val packageName = app?.packageName ?: pinnedGame?.filePath.orEmpty()
    val displayTitle = pinnedGame?.displayTitle ?: app?.label ?: "Android Applications"
    val iconBitmap = rememberAndroidAppIcon(packageName)
    val versionLabel = rememberAndroidAppVersion(packageName)
    val isPinned = pinnedGame != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("companion_android_inspector_view")
    ) {
        BlurredArtworkBackdrop(artModel = null, accentColor = AndroidGreen)

        if (packageName.isBlank()) {
            CompanionGlassCard(
                accentColor = AndroidGreen,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Android App Inspector",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Highlight any Android app on the main screen to inspect version, playtime, and App Info.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            CompanionGlassCard(
                accentColor = AndroidGreen,
                borderAccentAlpha = 0.40f,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (iconBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CompanionGlassTokens.PanelTop,
                            border = BorderStroke(1.dp, AndroidGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Image(
                                bitmap = iconBitmap,
                                contentDescription = displayTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AndroidGreen.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, AndroidGreen.copy(alpha = 0.45f)),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Android,
                                    contentDescription = null,
                                    tint = AndroidGreen,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = packageName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp
                            ),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            if (versionLabel.isNotBlank()) {
                                AppStatusPill(label = "v$versionLabel", accent = AndroidGreen)
                            }
                            if (isPinned) {
                                AppStatusPill(label = "Pinned", icon = Icons.Default.PushPin, accent = HardcoreGold)
                            }
                            if (isHidden) {
                                AppStatusPill(label = "Hidden", icon = Icons.Default.VisibilityOff, accent = TextSecondary)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val playTimeStr = PlaytimeTracker.formatPlayTime(pinnedGame?.totalPlayTimeMs ?: 0L).ifBlank { "0m" }
                    val launches = pinnedGame?.launchCount ?: 0
                    CompanionMetricTile(
                        label = "Playtime",
                        value = playTimeStr,
                        accent = CloudEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    CompanionMetricTile(
                        label = "Launches",
                        value = "${launches}x",
                        accent = KoreCyan,
                        modifier = Modifier.weight(1f)
                    )
                    CompanionMetricTile(
                        label = "Last Played",
                        value = formatLastPlayed(pinnedGame?.lastPlayedAt),
                        accent = HardcoreGold,
                        modifier = Modifier.weight(1.25f)
                    )
                }

                CompanionSlimPill(
                    label = "Android App Info",
                    icon = Icons.Default.Info,
                    accentColor = AndroidGreen,
                    contentColor = TextPrimary,
                    height = 36.dp,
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
                        .fillMaxWidth()
                        .testTag("companion_android_app_info_button")
                )
            }
        }
    }
}

@Composable
private fun AppStatusPill(
    label: String,
    accent: Color,
    icon: ImageVector? = null
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(10.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1
            )
        }
    }
}
