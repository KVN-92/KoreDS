package com.example.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.scanner.InstalledAppInfo

@Composable
internal fun InstalledAndroidPickerDialog(
    apps: List<InstalledAppInfo>,
    includedPackages: Set<String>,
    maxListHeight: Dp,
    onToggleApp: (InstalledAppInfo, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    com.example.ui.components.UnifiedAppPickerDialog(
        title = "Curate Android Games",
        subtitle = "Choose installed Android games to show in your Library",
        apps = apps,
        selectedPackages = includedPackages,
        onToggleApp = onToggleApp,
        onDismiss = onDismiss,
        defaultFilter = com.example.ui.components.UnifiedAppFilter.GAMES,
        selectedBadgeLabel = "In Library",
        unselectedBadgeLabel = "+ Add",
        maxListHeight = maxListHeight,
        testTag = "library_android_games_picker"
    )
}
