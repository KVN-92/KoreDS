package com.example.feature.emulator

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import com.example.data.launcher.ObtainiumEmulationPackCatalog
import com.example.data.launcher.ObtainiumPackAppEntry
import com.example.data.launcher.RecommendedEmulatorOption
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun launchExternalUrl(
    context: Context,
    url: String,
    onExternalAction: () -> Unit = {}
): Boolean {
    if (url.isBlank()) return false
    onExternalAction()
    return runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess
}

fun launchObtainiumAppInstall(
    context: Context,
    entry: ObtainiumPackAppEntry,
    isObtainiumInstalled: Boolean,
    onExternalAction: () -> Unit = {}
): Boolean {
    onExternalAction()
    if (isObtainiumInstalled) {
        val deepLinkOk = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(entry.buildObtainiumDeepLink())).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (deepLinkOk) return true
    }
    return launchExternalUrl(context, entry.url, onExternalAction = {})
}

fun launchRetroArchApp(
    context: Context,
    retroArchPackage: String?,
    onExternalAction: () -> Unit = {}
): Boolean {
    val pkg = retroArchPackage?.takeIf { it.isNotBlank() } ?: "com.retroarch.aarch64"
    val intent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } ?: return false
    onExternalAction()
    return runCatching { context.startActivity(intent) }.isSuccess
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendedStandaloneCard(
    option: RecommendedEmulatorOption.StandaloneObtainium,
    isObtainiumInstalled: Boolean,
    accent: Color,
    onAddInObtainium: () -> Unit,
    onOpenOfficialRelease: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val cardShape = RoundedCornerShape(12.dp)
    Surface(
        shape = cardShape,
        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (option.isPrimary) 1.25.dp else 1.dp,
            color = if (option.isPrimary) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recommended_standalone_${option.entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 28.dp else 32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (option.isDualScreenRecommended) Icons.Default.Layers else Icons.Default.Download,
                        contentDescription = null,
                        tint = if (option.isDualScreenRecommended) HardcoreGold else accent,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = option.entry.name,
                            style = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall)
                                .copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (option.isDualScreenRecommended) {
                            MiniRecBadge("Dual-Screen", HardcoreGold)
                        } else if (option.isPrimary) {
                            MiniRecBadge("Top Pick", accent)
                        }
                    }
                    Text(
                        text = option.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = if (isObtainiumInstalled) onAddInObtainium else onOpenOfficialRelease,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF060910)
                    ),
                    modifier = Modifier.testTag("rec_action_primary_${option.entry.id}")
                ) {
                    Icon(
                        imageVector = if (isObtainiumInstalled) Icons.Default.Download else Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isObtainiumInstalled) "Add in Obtainium" else "Open Official Release",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (isObtainiumInstalled) {
                    OutlinedButton(
                        onClick = onOpenOfficialRelease,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Official Site",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendedRetroArchCoreCard(
    option: RecommendedEmulatorOption.RetroArchCoreOption,
    isObtainiumInstalled: Boolean,
    accent: Color,
    onOpenRetroArch: () -> Unit,
    onConfirmInstalled: () -> Unit,
    onGetRetroArch: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val cardShape = RoundedCornerShape(12.dp)
    Surface(
        shape = cardShape,
        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (option.isPrimary) 1.25.dp else 1.dp,
            color = if (option.isPrimary) KoreCyan.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recommended_ra_core_${option.coreFileName}")
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 28.dp else 32.dp)
                        .clip(CircleShape)
                        .background(KoreCyan.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Memory,
                        contentDescription = null,
                        tint = KoreCyan,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = option.preset.displayName,
                            style = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall)
                                .copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (option.isPrimary) {
                            MiniRecBadge("Top Pick", KoreCyan)
                        }
                    }
                    Text(
                        text = option.coreDownloaderPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (option.isRetroArchInstalled) {
                    Button(
                        onClick = onOpenRetroArch,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFF060910)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Open RetroArch",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    OutlinedButton(
                        onClick = onConfirmInstalled,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("confirm_ra_core_${option.coreFileName}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = CloudEmerald
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "I Already Installed This Core",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = CloudEmerald
                        )
                    }
                } else {
                    Button(
                        onClick = onGetRetroArch,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KoreCyan,
                            contentColor = Color(0xFF060910)
                        )
                    ) {
                        Icon(
                            imageVector = if (isObtainiumInstalled) Icons.Default.Download else Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isObtainiumInstalled) "Add RetroArch in Obtainium" else "Get RetroArch (AArch64)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ObtainiumPackAttributionFooter(
    packVersionTag: String,
    isObtainiumInstalled: Boolean,
    onOpenFullPack: () -> Unit,
    onGetObtainium: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.04f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("obtainium_pack_attribution_footer")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = CloudEmerald,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Sideload catalog powered by ${ObtainiumEmulationPackCatalog.OBTAINIUM_REPO_OWNER}/${ObtainiumEmulationPackCatalog.OBTAINIUM_REPO_NAME} ($packVersionTag)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = TextSecondary
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Open Obtainium Pack",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = KoreCyan,
                    modifier = Modifier
                        .clickable(onClick = onOpenFullPack)
                        .testTag("obtainium_open_pack_link")
                )
                if (!isObtainiumInstalled) {
                    Text(
                        text = "Get Obtainium",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CloudEmerald,
                        modifier = Modifier
                            .clickable(onClick = onGetObtainium)
                            .testTag("obtainium_get_app_link")
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiniRecBadge(label: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
        )
    }
}
