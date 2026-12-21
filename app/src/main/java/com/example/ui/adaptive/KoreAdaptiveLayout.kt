package com.example.ui.adaptive

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.GridDensity

enum class KoreWidthClass {
    /** Portrait phones and narrow split-screen windows (< 600dp). */
    COMPACT,

    /** Landscape phones, 16:9 Android handhelds (Odin / Retroid), and small foldables (600dp–839dp). */
    MEDIUM,

    /** Tablets, unfolded foldables, and wide desktop/landscape displays (>= 840dp). */
    EXPANDED
}

/**
 * Container-driven adaptive layout specification computed from the root window bounds,
 * user grid density preference, and AYN Thor dual-screen hardware / simulator posture.
 */
data class KoreAdaptiveLayout(
    val windowWidth: Dp,
    val windowHeight: Dp,
    val widthClass: KoreWidthClass,
    val isCompactHeight: Boolean,
    val gridDensity: GridDensity,
    val useNavigationRail: Boolean,
    val showSideDetailPane: Boolean,
    val sideDetailPaneWidth: Dp,
    val consoleMinCellWidth: Dp,
    val gameMinCellWidth: Dp,
    val consoleCardHeight: Dp,
    val gridSpacing: Dp,
    val screenHorizontalPadding: Dp,
    val onboardingHeroHeight: Dp,
    val maxDialogListHeight: Dp,
    val useCompactLocalToolbar: Boolean,
    val useTwoColumnSettings: Boolean,
    val useTwoColumnRaGrid: Boolean,
    val showCompactPromptBar: Boolean
)

fun computeAdaptiveLayout(
    maxWidth: Dp,
    maxHeight: Dp,
    gridDensity: GridDensity,
    hardwareSecondaryConnected: Boolean,
    splitSimulatorActive: Boolean
): KoreAdaptiveLayout {
    val widthClass = when {
        maxWidth >= 840.dp -> KoreWidthClass.EXPANDED
        maxWidth >= 600.dp -> KoreWidthClass.MEDIUM
        else -> KoreWidthClass.COMPACT
    }

    val isCompactHeight = maxHeight < 480.dp
    val useNavigationRail = widthClass != KoreWidthClass.COMPACT
    val showSideDetailPane = widthClass == KoreWidthClass.EXPANDED &&
        !hardwareSecondaryConnected &&
        !splitSimulatorActive

    val sideDetailPaneWidth = if (showSideDetailPane) {
        (maxWidth * 0.34f).coerceIn(320.dp, 396.dp)
    } else {
        0.dp
    }

    val effectiveRailWidth = if (useNavigationRail) 80.dp else 0.dp
    val primaryContentWidth = (maxWidth - effectiveRailWidth - sideDetailPaneWidth).coerceAtLeast(280.dp)
    val fullTabContentWidth = (maxWidth - effectiveRailWidth).coerceAtLeast(300.dp)

    val (consoleMinWidth, gameMinWidth, consoleHeight, spacing) = when (gridDensity) {
        GridDensity.COMPACT -> when (widthClass) {
            KoreWidthClass.COMPACT -> Quad(112.dp, 106.dp, 114.dp, 8.dp)
            KoreWidthClass.MEDIUM -> Quad(132.dp, 120.dp, 118.dp, 10.dp)
            KoreWidthClass.EXPANDED -> Quad(140.dp, 128.dp, 126.dp, 10.dp)
        }
        GridDensity.COZY -> when (widthClass) {
            KoreWidthClass.COMPACT -> Quad(146.dp, 134.dp, 134.dp, 10.dp)
            KoreWidthClass.MEDIUM -> Quad(158.dp, 142.dp, 136.dp, 12.dp)
            KoreWidthClass.EXPANDED -> Quad(168.dp, 152.dp, 146.dp, 14.dp)
        }
        GridDensity.SPACIOUS -> when (widthClass) {
            KoreWidthClass.COMPACT -> Quad(172.dp, 162.dp, 152.dp, 12.dp)
            KoreWidthClass.MEDIUM -> Quad(192.dp, 174.dp, 156.dp, 14.dp)
            KoreWidthClass.EXPANDED -> Quad(204.dp, 186.dp, 166.dp, 16.dp)
        }
    }

    val screenHorizontalPadding = when (widthClass) {
        KoreWidthClass.COMPACT -> 12.dp
        KoreWidthClass.MEDIUM -> 16.dp
        KoreWidthClass.EXPANDED -> 20.dp
    }

    val onboardingHeroHeight = when {
        isCompactHeight -> 108.dp
        widthClass == KoreWidthClass.EXPANDED -> 176.dp
        else -> 148.dp
    }

    val maxDialogListHeight = (maxHeight * 0.42f).coerceIn(136.dp, 320.dp)

    return KoreAdaptiveLayout(
        windowWidth = maxWidth,
        windowHeight = maxHeight,
        widthClass = widthClass,
        isCompactHeight = isCompactHeight,
        gridDensity = gridDensity,
        useNavigationRail = useNavigationRail,
        showSideDetailPane = showSideDetailPane,
        sideDetailPaneWidth = sideDetailPaneWidth,
        consoleMinCellWidth = consoleMinWidth,
        gameMinCellWidth = gameMinWidth,
        consoleCardHeight = consoleHeight,
        gridSpacing = spacing,
        screenHorizontalPadding = screenHorizontalPadding,
        onboardingHeroHeight = onboardingHeroHeight,
        maxDialogListHeight = maxDialogListHeight,
        useCompactLocalToolbar = primaryContentWidth < 520.dp,
        useTwoColumnSettings = fullTabContentWidth >= 820.dp,
        useTwoColumnRaGrid = fullTabContentWidth >= 700.dp,
        showCompactPromptBar = widthClass == KoreWidthClass.COMPACT || isCompactHeight
    )
}

private data class Quad(
    val a: Dp,
    val b: Dp,
    val c: Dp,
    val d: Dp
)
