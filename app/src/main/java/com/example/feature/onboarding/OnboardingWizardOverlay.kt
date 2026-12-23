package com.example.feature.onboarding

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.storage.WorkspaceStatusSnapshot
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.OsThemeAccent
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.feature.cloud.CloudLibraryUiState
import com.example.feature.home.HomeHubPreset
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.feature.shell.GridNavEvent
import com.example.system.AppRefreshRate
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

private enum class OnboardingFolderTarget {
    WORKSPACE_ROOT,
    MICRO_SD_ROMS
}

/**
 * Centered full-bleed Obsidian Glass 8-step First-Time Console Setup Wizard.
 * Supports full controller + touch parity, clickable progress pills, live preview of controls &
 * themes, SAF-only folder pickers, plain-English permissions, optional RomM/RA modals, and
 * synchronized Screen 2 Companion Welcome Guide updates.
 */
@Composable
fun OnboardingWizardOverlay(
    onboardingState: OnboardingSessionState,
    settings: UserSettings,
    permissionState: SystemPermissionState,
    workspaceStatus: WorkspaceStatusSnapshot,
    permissionsManager: SystemPermissionsManager,
    cloudState: CloudLibraryUiState,
    raState: RetroAchievementsUiState,
    installedEmulatorCount: Int,
    detectedCoreCount: Int,
    isScanningEmulators: Boolean,
    isDualScreenActive: Boolean,
    useTransparentCards: Boolean,
    isControllerMode: Boolean,
    navEvents: SharedFlow<GridNavEvent> = MutableSharedFlow(),
    onSelectStep: (OnboardingStep) -> Unit,
    onFocusedItemChanged: (String?) -> Unit,
    onShowSkipConfirm: (Boolean) -> Unit,
    onSetAccountModal: (OnboardingAccountModal) -> Unit,
    onToggleMorePermissions: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onSetButtonLayout: (FaceButtonLayout) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetUiSounds: (Boolean) -> Unit,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetRefreshRate: (AppRefreshRate) -> Unit,
    onSetPerPageThemes: (Boolean) -> Unit,
    onSetOsAccent: (OsThemeAccent) -> Unit,
    onSetBackdrop: (Boolean) -> Unit,
    onApplyWorkspaceFolder: (rootPath: String) -> Unit,
    onApplyMicroSdFolder: (sdPath: String) -> Unit,
    onCreateConsoleFolders: () -> Unit,
    onRescanEmulators: () -> Unit,
    onApplyHomePreset: (HomeHubPreset) -> Unit,
    onSetTransparentCards: (Boolean) -> Unit,
    onSetShowAppsPage: (Boolean) -> Unit,
    onSetShowCloudPage: (Boolean) -> Unit,
    onSetShowTrophiesPage: (Boolean) -> Unit,
    onSetShowDownloadsPage: (Boolean) -> Unit,
    onRommLogin: (baseUrl: String, authMode: RommAuthMode, username: String, password: String, apiToken: String) -> Unit,
    onRaSaveAndSync: (username: String, apiKey: String) -> Unit,
    onSetTextEditing: (Boolean) -> Unit,
    onFinish: () -> Unit,
    onExitBackToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    obtainiumPackVersionTag: String = "v9.0.0",
    onOpenObtainiumPack: () -> Unit = {}
) {
    val context = LocalContext.current
    val osTheme = LocalKoreOsTheme.current
    val accent = osTheme.accent
    val reduceMotion = osTheme.reduceMotion
    val currentStep = onboardingState.currentStep
    var selectedPreset by remember { mutableStateOf(HomeHubPreset.BALANCED_HUB) }
    var pendingFolderTarget by remember { mutableStateOf<OnboardingFolderTarget?>(null) }

    val settingsReturnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermissions()
    }
    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val target = pendingFolderTarget
        pendingFolderTarget = null
        val resolved = treeUri?.let(::resolveOnboardingFolderPath)
        if (target != null && !resolved.isNullOrBlank()) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            when (target) {
                OnboardingFolderTarget.WORKSPACE_ROOT -> onApplyWorkspaceFolder(resolved)
                OnboardingFolderTarget.MICRO_SD_ROMS -> onApplyMicroSdFolder(resolved)
            }
        }
    }

    fun launchSystemIntent(intent: Intent) {
        val launched = runCatching { settingsReturnLauncher.launch(intent) }.isSuccess
        if (!launched) {
            runCatching {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun launchRuntimePermission(permission: String) {
        runCatching { runtimePermissionLauncher.launch(permission) }
            .onFailure { onRefreshPermissions() }
    }

    // Back handler inside the wizard
    BackHandler(enabled = true) {
        when {
            onboardingState.activeAccountModal != OnboardingAccountModal.NONE -> {
                onSetAccountModal(OnboardingAccountModal.NONE)
            }
            onboardingState.showSkipConfirmDialog -> {
                onShowSkipConfirm(false)
            }
            currentStep.index > 0 -> {
                onSelectStep(OnboardingStep.fromIndex(currentStep.index - 1))
            }
            onboardingState.isRerunFromSettings -> {
                onExitBackToSettings()
            }
        }
    }

    // Ordered focusable item IDs for deterministic controller navigation per step
    val focusItems = remember(currentStep, isDualScreenActive, onboardingState.showMorePermissions) {
        buildFocusItemIds(currentStep, isDualScreenActive, onboardingState.showMorePermissions)
    }
    var focusedIdx by remember(currentStep) { mutableIntStateOf(-1) }
    val scrollState = rememberScrollState()
    val itemActions = remember { mutableMapOf<String, () -> Unit>() }

    LaunchedEffect(currentStep) {
        focusedIdx = -1
        scrollState.scrollTo(0)
    }

    val currentFocusItems by rememberUpdatedState(focusItems)
    val currentOnboardingState by rememberUpdatedState(onboardingState)
    val currentOnFocusedItemChanged by rememberUpdatedState(onFocusedItemChanged)
    val currentHaptics by rememberUpdatedState(settings.focusHapticsEnabled)
    val currentSounds by rememberUpdatedState(settings.uiSoundsEnabled)

    LaunchedEffect(navEvents) {
        navEvents.collect { event ->
            val activeState = currentOnboardingState
            if (activeState.activeAccountModal != OnboardingAccountModal.NONE ||
                activeState.showSkipConfirmDialog
            ) {
                return@collect
            }
            val items = currentFocusItems
            if (items.isEmpty()) return@collect
            when (event) {
                GridNavEvent.MOVE_DOWN, GridNavEvent.MOVE_RIGHT -> {
                    val next = if (focusedIdx < items.lastIndex) focusedIdx + 1 else 0
                    focusedIdx = next
                    currentOnFocusedItemChanged(items[next])
                    HapticHelper.performFocusTick(context, currentHaptics)
                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, currentSounds)
                }
                GridNavEvent.MOVE_UP, GridNavEvent.MOVE_LEFT -> {
                    val prev = if (focusedIdx > 0) focusedIdx - 1 else items.lastIndex
                    focusedIdx = prev
                    currentOnFocusedItemChanged(items[prev])
                    HapticHelper.performFocusTick(context, currentHaptics)
                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, currentSounds)
                }
                GridNavEvent.PAGE_DOWN -> {
                    scrollState.animateScrollTo((scrollState.value + 320).coerceAtMost(scrollState.maxValue))
                }
                GridNavEvent.PAGE_UP -> {
                    scrollState.animateScrollTo((scrollState.value - 320).coerceAtLeast(0))
                }
                GridNavEvent.CONFIRM -> {
                    val targetId = items.getOrNull(focusedIdx) ?: items.firstOrNull()
                    if (targetId != null) {
                        currentOnFocusedItemChanged(targetId)
                        itemActions[targetId]?.invoke()
                    }
                }
            }
        }
    }

    val advanceStep: () -> Unit = {
        if (currentStep.index < OnboardingStep.entries.lastIndex) {
            onSelectStep(OnboardingStep.fromIndex(currentStep.index + 1))
        } else {
            onFinish()
        }
    }
    val stepBack: () -> Unit = {
        if (currentStep.index > 0) {
            onSelectStep(OnboardingStep.fromIndex(currentStep.index - 1))
        } else if (onboardingState.isRerunFromSettings) {
            onExitBackToSettings()
        }
    }
    val handleSkipOrExit: () -> Unit = {
        if (onboardingState.isRerunFromSettings) {
            onExitBackToSettings()
        } else {
            onShowSkipConfirm(true)
        }
    }

    SideEffect {
        itemActions.clear()
        itemActions["welcome_start"] = advanceStep
        itemActions["welcome_skip"] = handleSkipOrExit
        itemActions["layout_nintendo"] = { onSetButtonLayout(FaceButtonLayout.NINTENDO) }
        itemActions["layout_ayn"] = { onSetButtonLayout(FaceButtonLayout.AYN) }
        itemActions["layout_xbox"] = { onSetButtonLayout(FaceButtonLayout.XBOX) }
        itemActions["toggle_haptics"] = { onSetHaptics(!settings.focusHapticsEnabled) }
        itemActions["toggle_sounds"] = { onSetUiSounds(!settings.uiSoundsEnabled) }
        itemActions["display_auto"] = { onSetDisplayMode(DisplayMode.AUTO) }
        itemActions["display_dual"] = { onSetDisplayMode(DisplayMode.DUAL_SCREEN) }
        itemActions["display_single"] = { onSetDisplayMode(DisplayMode.SINGLE_SCREEN) }
        itemActions["refresh_30"] = { onSetRefreshRate(AppRefreshRate.HZ_30) }
        itemActions["refresh_60"] = { onSetRefreshRate(AppRefreshRate.HZ_60) }
        itemActions["refresh_120"] = { onSetRefreshRate(AppRefreshRate.HZ_120) }
        itemActions["toggle_per_page_themes"] = { onSetPerPageThemes(!settings.perPageThemesEnabled) }
        OsThemeAccent.entries.forEach { entry ->
            itemActions["accent_${entry.id}"] = { onSetOsAccent(entry) }
        }
        itemActions["toggle_backdrop"] = { onSetBackdrop(!settings.atmosphericBackdropEnabled) }
        itemActions["perm_storage"] = {
            if (!permissionState.hasAllFilesAccess) launchSystemIntent(permissionsManager.createAllFilesIntent())
        }
        itemActions["perm_overlay"] = {
            if (!permissionState.canDrawOverlays) launchSystemIntent(permissionsManager.createOverlayPermissionIntent())
        }
        itemActions["perm_home"] = {
            if (!permissionState.isDefaultHome) launchSystemIntent(permissionsManager.createRequestHomeRoleIntent())
        }
        itemActions["perm_usage"] = {
            if (!permissionState.hasUsageStatsAccess) launchSystemIntent(permissionsManager.createUsageAccessIntent())
        }
        itemActions["perm_brightness"] = {
            if (!permissionState.canWriteSystemSettings) launchSystemIntent(permissionsManager.createWriteSettingsIntent())
        }
        itemActions["perm_notifications"] = {
            if (!permissionState.hasNotificationPermission) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    launchRuntimePermission(android.Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    launchSystemIntent(permissionsManager.createNotificationSettingsIntent())
                }
            }
        }
        itemActions["perm_updates"] = {
            if (!permissionState.canInstallUnknownApps) launchSystemIntent(permissionsManager.createInstallUnknownAppsIntent())
        }
        itemActions["more_permissions"] = onToggleMorePermissions
        itemActions["perm_battery"] = {
            if (!permissionState.isIgnoringBatteryOptimizations) launchSystemIntent(permissionsManager.createBatteryExemptionIntent())
        }
        itemActions["perm_bluetooth"] = {
            if (!permissionState.hasBluetoothConnect) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    launchRuntimePermission(android.Manifest.permission.BLUETOOTH_CONNECT)
                } else {
                    launchSystemIntent(permissionsManager.createBluetoothSettingsIntent())
                }
            }
        }
        itemActions["perm_location"] = {
            if (!permissionState.hasCoarseLocationPermission) launchRuntimePermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        itemActions["perm_calendar"] = {
            if (!permissionState.hasReadCalendarPermission) launchRuntimePermission(android.Manifest.permission.READ_CALENDAR)
        }
        itemActions["perm_mic"] = {
            if (!permissionState.hasRecordAudioPermission) launchRuntimePermission(android.Manifest.permission.RECORD_AUDIO)
        }
        itemActions["perm_dnd"] = {
            if (!permissionState.hasDndPolicyAccess) launchSystemIntent(permissionsManager.createDndAccessIntent())
        }
        itemActions["perm_media"] = {
            if (!permissionState.hasNotificationListenerAccess) launchSystemIntent(permissionsManager.createNotificationListenerIntent())
        }
        itemActions["pick_workspace"] = {
            pendingFolderTarget = OnboardingFolderTarget.WORKSPACE_ROOT
            runCatching { folderPickerLauncher.launch(null) }
        }
        itemActions["create_folders"] = onCreateConsoleFolders
        itemActions["pick_sd"] = {
            pendingFolderTarget = OnboardingFolderTarget.MICRO_SD_ROMS
            runCatching { folderPickerLauncher.launch(null) }
        }
        itemActions["rescan_emulators"] = onRescanEmulators
        itemActions["obtainium_pack"] = onOpenObtainiumPack
        HomeHubPreset.entries.forEach { preset ->
            itemActions["preset_${preset.id}"] = {
                selectedPreset = preset
                onApplyHomePreset(preset)
            }
        }
        itemActions["toggle_glass_cards"] = { onSetTransparentCards(!useTransparentCards) }
        itemActions["page_apps"] = { onSetShowAppsPage(!settings.showAppsPage) }
        itemActions["page_cloud"] = { onSetShowCloudPage(!settings.showCloudPage) }
        itemActions["page_trophies"] = { onSetShowTrophiesPage(!settings.showTrophiesPage) }
        itemActions["page_downloads"] = { onSetShowDownloadsPage(!settings.showDownloadsPage) }
        itemActions["connect_romm"] = { onSetAccountModal(OnboardingAccountModal.ROMM) }
        itemActions["connect_ra"] = { onSetAccountModal(OnboardingAccountModal.RETRO_ACHIEVEMENTS) }
        itemActions["finish_enter"] = onFinish
        itemActions["nav_back"] = stepBack
        itemActions["nav_next"] = advanceStep
    }

    val activeFocusedId = onboardingState.focusedItemId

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
                            accent.copy(alpha = 0.22f),
                            CloudEmerald.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.maxDimension * 0.68f
                    ),
                    radius = size.maxDimension * 0.68f,
                    center = Offset(size.width * 0.5f, 0f)
                )
            }
            .testTag("onboarding_wizard_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 780.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top clickable 8-step progress pill bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .testTag("onboarding_progress_bar"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OnboardingStep.entries.forEach { step ->
                        val isCurrent = step == currentStep
                        val isCompleted = step.index < currentStep.index
                        val canJump = step.index <= onboardingState.highestStepReached
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                isCurrent -> accent.copy(alpha = 0.24f)
                                isCompleted -> CloudEmerald.copy(alpha = 0.16f)
                                else -> Color.White.copy(alpha = 0.06f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isCurrent -> accent.copy(alpha = 0.85f)
                                    isCompleted -> CloudEmerald.copy(alpha = 0.45f)
                                    else -> Color.White.copy(alpha = 0.10f)
                                }
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .let { if (canJump) it.clickable { onSelectStep(step) } else it }
                                .testTag("onboarding_step_pill_${step.index}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isCompleted) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = CloudEmerald,
                                        modifier = Modifier.size(12.dp)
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
                                        isCompleted -> CloudEmerald
                                        else -> TextMuted
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Step ${currentStep.index + 1} / ${OnboardingStep.entries.size}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = accent,
                    maxLines = 1
                )

                if (onboardingState.isRerunFromSettings) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onExitBackToSettings() }
                            .testTag("onboarding_back_to_settings_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Back to Settings",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Centered Frosted Obsidian Glass Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0E1422).copy(alpha = 0.88f),
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.18f),
                            accent.copy(alpha = 0.25f),
                            Color.White.copy(alpha = 0.05f)
                        )
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentStep != OnboardingStep.WELCOME && currentStep != OnboardingStep.READY) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = currentStep.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                                modifier = Modifier.testTag("onboarding_step_title")
                            )
                            Text(
                                text = currentStep.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        AnimatedContent(
                            targetState = currentStep,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                                } else {
                                    val dir = if (targetState.index >= initialState.index) 1 else -1
                                    (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { dir * it / 16 })
                                        .togetherWith(fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -dir * it / 18 })
                                }
                            },
                            label = "onboarding_step_content"
                        ) { step ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState),
                                verticalArrangement = Arrangement.Center
                            ) {
                                when (step) {
                                    OnboardingStep.WELCOME -> OnboardingWelcomeContent(
                                        isRerunFromSettings = onboardingState.isRerunFromSettings,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onStart = advanceStep,
                                        onSkipOrExit = handleSkipOrExit
                                    )

                                    OnboardingStep.CONTROLS -> OnboardingControlsContent(
                                        settings = settings,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onSelectLayout = {
                                            onFocusedItemChanged("layout_${it.name.lowercase()}")
                                            onSetButtonLayout(it)
                                        },
                                        onSetHaptics = {
                                            onFocusedItemChanged("toggle_haptics")
                                            onSetHaptics(it)
                                        },
                                        onSetUiSounds = {
                                            onFocusedItemChanged("toggle_sounds")
                                            onSetUiSounds(it)
                                        }
                                    )

                                    OnboardingStep.DISPLAY_THEME -> OnboardingDisplayThemeContent(
                                        settings = settings,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onSetDisplayMode = {
                                            onFocusedItemChanged("display_${it.name.lowercase().removeSuffix("_screen")}")
                                            onSetDisplayMode(it)
                                        },
                                        onSetRefreshRate = {
                                            onFocusedItemChanged("refresh_${it.name.substringAfter("_")}")
                                            onSetRefreshRate(it)
                                        },
                                        onSetPerPageThemes = {
                                            onFocusedItemChanged("toggle_per_page_themes")
                                            onSetPerPageThemes(it)
                                        },
                                        onSetOsAccent = {
                                            onFocusedItemChanged("accent_${it.id}")
                                            onSetOsAccent(it)
                                        },
                                        onSetBackdrop = {
                                            onFocusedItemChanged("toggle_backdrop")
                                            onSetBackdrop(it)
                                        }
                                    )

                                    OnboardingStep.PERMISSIONS -> OnboardingPermissionsContent(
                                        permissionState = permissionState,
                                        isDualScreenActive = isDualScreenActive,
                                        showMorePermissions = onboardingState.showMorePermissions,
                                        permissionsManager = permissionsManager,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onToggleMorePermissions = {
                                            onFocusedItemChanged("more_permissions")
                                            onToggleMorePermissions()
                                        },
                                        onLaunchSystemIntent = ::launchSystemIntent,
                                        onRequestRuntimePermission = ::launchRuntimePermission
                                    )

                                    OnboardingStep.FOLDERS_EMULATORS -> OnboardingFoldersEmulatorsContent(
                                        settings = settings,
                                        workspaceStatus = workspaceStatus,
                                        installedEmulatorCount = installedEmulatorCount,
                                        detectedCoreCount = detectedCoreCount,
                                        isScanningEmulators = isScanningEmulators,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onPickWorkspaceFolder = {
                                            onFocusedItemChanged("pick_workspace")
                                            pendingFolderTarget = OnboardingFolderTarget.WORKSPACE_ROOT
                                            runCatching { folderPickerLauncher.launch(null) }
                                        },
                                        onCreateConsoleFolders = {
                                            onFocusedItemChanged("create_folders")
                                            onCreateConsoleFolders()
                                        },
                                        onPickMicroSdFolder = {
                                            onFocusedItemChanged("pick_sd")
                                            pendingFolderTarget = OnboardingFolderTarget.MICRO_SD_ROMS
                                            runCatching { folderPickerLauncher.launch(null) }
                                        },
                                        onRescanEmulators = {
                                            onFocusedItemChanged("rescan_emulators")
                                            onRescanEmulators()
                                        },
                                        obtainiumPackVersionTag = obtainiumPackVersionTag,
                                        onOpenObtainiumPack = {
                                            onFocusedItemChanged("obtainium_pack")
                                            onOpenObtainiumPack()
                                        }
                                    )

                                    OnboardingStep.HOME_PAGES -> OnboardingHomePagesContent(
                                        settings = settings,
                                        useTransparentCards = useTransparentCards,
                                        selectedPreset = selectedPreset,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onApplyPreset = {
                                            onFocusedItemChanged("preset_${it.id}")
                                            selectedPreset = it
                                            onApplyHomePreset(it)
                                        },
                                        onSetTransparentCards = {
                                            onFocusedItemChanged("toggle_glass_cards")
                                            onSetTransparentCards(it)
                                        },
                                        onSetShowAppsPage = {
                                            onFocusedItemChanged("page_apps")
                                            onSetShowAppsPage(it)
                                        },
                                        onSetShowCloudPage = {
                                            onFocusedItemChanged("page_cloud")
                                            onSetShowCloudPage(it)
                                        },
                                        onSetShowTrophiesPage = {
                                            onFocusedItemChanged("page_trophies")
                                            onSetShowTrophiesPage(it)
                                        },
                                        onSetShowDownloadsPage = {
                                            onFocusedItemChanged("page_downloads")
                                            onSetShowDownloadsPage(it)
                                        }
                                    )

                                    OnboardingStep.ACCOUNTS -> OnboardingAccountsContent(
                                        settings = settings,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onOpenRommModal = {
                                            onFocusedItemChanged("connect_romm")
                                            onSetAccountModal(OnboardingAccountModal.ROMM)
                                        },
                                        onOpenRaModal = {
                                            onFocusedItemChanged("connect_ra")
                                            onSetAccountModal(OnboardingAccountModal.RETRO_ACHIEVEMENTS)
                                        }
                                    )

                                    OnboardingStep.READY -> OnboardingReadyContent(
                                        settings = settings,
                                        permissionState = permissionState,
                                        isDualScreenActive = isDualScreenActive,
                                        selectedPreset = selectedPreset,
                                        installedEmulatorCount = installedEmulatorCount,
                                        focusedItemId = activeFocusedId,
                                        isControllerMode = isControllerMode,
                                        onFinish = onFinish
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Footer Navigation Bar (hidden on Welcome where CTA is centered)
            if (currentStep != OnboardingStep.WELCOME) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = stepBack,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                        modifier = Modifier
                            .koreConsoleFocusHalo(
                                focused = isControllerMode && activeFocusedId == "nav_back",
                                shape = RoundedCornerShape(12.dp),
                                accentColor = accent,
                                borderWidth = 2.dp,
                                enableShimmer = false
                            )
                            .testTag("onboarding_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back")
                    }

                    if (isControllerMode) {
                        Text(
                            text = "D-Pad Move • A Select • B Back • L1/R1 Steps",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (currentStep != OnboardingStep.READY) {
                        val essentialsGranted = OnboardingGuideCatalog.countEssentialGranted(permissionState, isDualScreenActive)
                        val essentialsTotal = OnboardingGuideCatalog.essentialCount(isDualScreenActive)
                        val nextLabel = when {
                            currentStep == OnboardingStep.PERMISSIONS && essentialsGranted < essentialsTotal -> "Set Up Later"
                            currentStep == OnboardingStep.ACCOUNTS -> "Skip for Now"
                            else -> "Continue"
                        }
                        Button(
                            onClick = advanceStep,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF060910)
                            ),
                            modifier = Modifier
                                .koreConsoleFocusHalo(
                                    focused = isControllerMode && activeFocusedId == "nav_next",
                                    shape = RoundedCornerShape(12.dp),
                                    accentColor = accent,
                                    borderWidth = 2.dp,
                                    enableShimmer = false
                                )
                                .testTag("onboarding_next_button")
                        ) {
                            Text(nextLabel, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }
        }

        // Gentle Skip Setup confirmation modal (rendered inline inside root Box)
        if (onboardingState.showSkipConfirmDialog) {
            OnboardingInlineModalScrim(onDismiss = { onShowSkipConfirm(false) }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0F1624),
                    border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_skip_confirm_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Skip First-Time Setup?",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "No problem! You'll land straight in KoreDS with friendly defaults, and you can re-run this setup wizard anytime under Settings → Updates & About.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            Button(
                                onClick = { onShowSkipConfirm(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF060910))
                            ) {
                                Text("Keep Setting Up", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onShowSkipConfirm(false)
                                    onFinish()
                                },
                                modifier = Modifier.testTag("onboarding_confirm_skip_button")
                            ) {
                                Text("Skip for Now")
                            }
                        }
                    }
                }
            }
        }

        // Inline optional RomM / RetroAchievements sign-in modals
        when (onboardingState.activeAccountModal) {
            OnboardingAccountModal.ROMM -> OnboardingRommLoginDialog(
                settings = settings,
                cloudState = cloudState,
                onLogin = onRommLogin,
                onSetTextEditing = onSetTextEditing,
                onDismiss = { onSetAccountModal(OnboardingAccountModal.NONE) }
            )
            OnboardingAccountModal.RETRO_ACHIEVEMENTS -> OnboardingRaLoginDialog(
                settings = settings,
                raState = raState,
                onSaveAndSync = onRaSaveAndSync,
                onSetTextEditing = onSetTextEditing,
                onDismiss = { onSetAccountModal(OnboardingAccountModal.NONE) }
            )
            OnboardingAccountModal.NONE -> Unit
        }
    }
}

private fun buildFocusItemIds(
    step: OnboardingStep,
    isDualScreenActive: Boolean,
    showMorePermissions: Boolean
): List<String> = when (step) {
    OnboardingStep.WELCOME -> listOf("welcome_start", "welcome_skip")
    OnboardingStep.CONTROLS -> listOf(
        "layout_nintendo", "layout_ayn", "layout_xbox",
        "toggle_haptics", "toggle_sounds",
        "nav_back", "nav_next"
    )
    OnboardingStep.DISPLAY_THEME -> buildList {
        addAll(listOf("display_auto", "display_dual", "display_single"))
        addAll(listOf("refresh_30", "refresh_60", "refresh_120"))
        add("toggle_per_page_themes")
        OsThemeAccent.entries.forEach { add("accent_${it.id}") }
        add("toggle_backdrop")
        addAll(listOf("nav_back", "nav_next"))
    }
    OnboardingStep.PERMISSIONS -> buildList {
        add("perm_storage")
        if (isDualScreenActive) add("perm_overlay")
        add("perm_home")
        addAll(listOf("perm_usage", "perm_brightness", "perm_notifications", "perm_updates"))
        add("more_permissions")
        if (showMorePermissions) {
            addAll(
                listOf(
                    "perm_battery", "perm_bluetooth", "perm_location",
                    "perm_calendar", "perm_mic", "perm_dnd", "perm_media"
                )
            )
        }
        addAll(listOf("nav_back", "nav_next"))
    }
    OnboardingStep.FOLDERS_EMULATORS -> listOf(
        "pick_workspace", "create_folders", "pick_sd", "rescan_emulators", "obtainium_pack",
        "nav_back", "nav_next"
    )
    OnboardingStep.HOME_PAGES -> buildList {
        HomeHubPreset.entries.forEach { add("preset_${it.id}") }
        add("toggle_glass_cards")
        addAll(listOf("page_apps", "page_cloud", "page_trophies", "page_downloads"))
        addAll(listOf("nav_back", "nav_next"))
    }
    OnboardingStep.ACCOUNTS -> listOf("connect_romm", "connect_ra", "nav_back", "nav_next")
    OnboardingStep.READY -> listOf("finish_enter", "nav_back")
}

private fun resolveOnboardingFolderPath(treeUri: Uri): String? {
    val seg = treeUri.lastPathSegment ?: return null
    return when {
        seg.startsWith("primary:") -> "/storage/emulated/0/${seg.removePrefix("primary:")}"
        seg.contains(":") -> {
            val parts = seg.split(":", limit = 2)
            "/storage/${parts[0]}/${parts[1]}"
        }
        else -> null
    }
}
