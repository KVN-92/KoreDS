package com.example.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TipsAndUpdates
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
import com.example.data.local.UserSettings
import com.example.system.SystemPermissionState
import com.example.ui.dualscreen.CompanionCapsuleProgressBar
import com.example.ui.dualscreen.CompanionGlassCard
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Screen 2 Live Companion Welcome Guide displayed during first-time setup on dual-screen
 * handhelds. Dynamically mirrors whichever setting, permission, or step is highlighted on
 * Screen 1 in warm, plain English with touch-friendly quick navigation helpers.
 */
@Composable
fun OnboardingCompanionView(
    onboardingState: OnboardingSessionState,
    settings: UserSettings,
    permissionState: SystemPermissionState,
    isDualScreenActive: Boolean,
    onSelectStep: (OnboardingStep) -> Unit,
    onStepBack: () -> Unit,
    onStepNext: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val osAccent = LocalKoreOsTheme.current.accent
    val currentStep = onboardingState.currentStep
    val totalSteps = OnboardingStep.entries.size
    val progressFraction = (currentStep.index + 1).toFloat() / totalSteps.toFloat()
    val guide = OnboardingGuideCatalog.resolve(
        step = currentStep,
        focusedItemId = onboardingState.focusedItemId,
        settings = settings,
        permissionState = permissionState,
        isDualScreenActive = isDualScreenActive
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(6.dp)
            .testTag("onboarding_companion_view"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header + live setup progress bar
        CompanionGlassCard(
            accentColor = osAccent,
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(osAccent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = osAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "Welcome Guide",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = osAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, osAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Step ${currentStep.index + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = osAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            CompanionCapsuleProgressBar(
                progress = progressFraction,
                accentColor = osAccent,
                height = 7.dp
            )

            // Quick tap pills to jump back to completed steps
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OnboardingStep.entries.forEach { step ->
                    val isCurrent = step == currentStep
                    val isDone = step.index < currentStep.index
                    val canTap = step.index <= onboardingState.highestStepReached
                    val bg = when {
                        isCurrent -> osAccent.copy(alpha = 0.24f)
                        isDone -> CloudEmerald.copy(alpha = 0.14f)
                        else -> Color.White.copy(alpha = 0.05f)
                    }
                    val border = when {
                        isCurrent -> osAccent.copy(alpha = 0.72f)
                        isDone -> CloudEmerald.copy(alpha = 0.42f)
                        else -> Color.White.copy(alpha = 0.10f)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = bg,
                        border = BorderStroke(1.dp, border),
                        modifier = if (canTap) Modifier.clickable { onSelectStep(step) } else Modifier
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = CloudEmerald,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = step.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = when {
                                    isCurrent -> TextPrimary
                                    isDone -> CloudEmerald
                                    else -> TextMuted
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Dynamic live plain-English spotlight explaining the highlighted control
        CompanionGlassCard(
            accentColor = osAccent,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedContent(
                    targetState = guide,
                    transitionSpec = {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(120)))
                    },
                    label = "onboarding_companion_guide_fade"
                ) { active ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = osAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, osAccent.copy(alpha = 0.40f))
                        ) {
                            Text(
                                text = active.badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = osAccent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Text(
                            text = active.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextPrimary,
                            modifier = Modifier.testTag("onboarding_companion_guide_title")
                        )

                        Text(
                            text = active.explanation,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = HardcoreGold.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.32f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = HardcoreGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = active.tip,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = TextPrimary.copy(alpha = 0.90f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick touch Back / Next helper strip on Screen 2
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentStep.index > 0) {
                OutlinedButton(
                    onClick = onStepBack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Back", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val isLast = currentStep == OnboardingStep.READY
            Button(
                onClick = if (isLast) onFinish else onStepNext,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = osAccent,
                    contentColor = Color(0xFF060910)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.weight(1.4f)
            ) {
                Text(
                    text = if (isLast) "Enter KoreDS" else if (currentStep == OnboardingStep.WELCOME) "Get Started" else "Continue",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.size(6.dp))
                Icon(
                    imageVector = if (isLast) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
