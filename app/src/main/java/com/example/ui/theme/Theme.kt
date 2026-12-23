package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.plugins.KoreTab
import com.example.data.local.ConsoleBackdropStyle
import com.example.data.local.ConsoleSoundPack
import com.example.data.local.OsThemeAccent

enum class NavDirection {
    NONE,
    LEFT,
    RIGHT,
    UP,
    DOWN
}

@Immutable
data class NavDirectionImpulse(
    val direction: NavDirection = NavDirection.NONE,
    val seq: Long = 0L
)

val LocalNavDirectionImpulse = compositionLocalOf { NavDirectionImpulse() }

fun accentColorForTab(tab: KoreTab): Color = when (tab) {
    KoreTab.HOME -> Color(0xFF00E5FF)               // Electric Cyan
    KoreTab.LOCAL_LIBRARY -> Color(0xFF818CF8)      // Royal Indigo
    KoreTab.ANDROID_APPS -> Color(0xFF10B981)       // Vivid Emerald
    KoreTab.CLOUD_LIBRARY -> Color(0xFFF45BA5)      // Electric Magenta
    KoreTab.RETRO_ACHIEVEMENTS -> Color(0xFFFFB800) // Hardcore Gold
    KoreTab.DOWNLOADS -> Color(0xFFFF7849)          // Coral / Warm Orange
    KoreTab.SETTINGS -> Color(0xFFC084FC)           // Soft Lavender
}

/**
 * Shared machined industrial hardware geometry across panels, console plates, action keys,
 * keycaps, modals, and frameless game posters.
 */
object KoreHardwareShapes {
    val Panel = CutCornerShape(topEnd = 12.dp, bottomStart = 10.dp)
    val ConsolePlate = CutCornerShape(topEnd = 14.dp, bottomStart = 10.dp)
    val Button = CutCornerShape(topEnd = 7.dp, bottomStart = 7.dp)
    val Keycap = CutCornerShape(topEnd = 5.dp, bottomStart = 5.dp)
    val Tag = CutCornerShape(topEnd = 4.dp, bottomStart = 4.dp)
    val Modal = CutCornerShape(topEnd = 16.dp, bottomStart = 14.dp)
    val Poster = RoundedCornerShape(4.dp)
    val Rail = CutCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 6.dp, bottomEnd = 6.dp)
}

@Immutable
data class KoreOsThemeConfig(
    val accent: Color = KoreCyan,
    val accentId: OsThemeAccent = OsThemeAccent.CYAN,
    val atmosphericBackdrop: Boolean = true,
    val reduceMotion: Boolean = false,
    val perPageThemesEnabled: Boolean = true,
    val backdropStyle: ConsoleBackdropStyle = ConsoleBackdropStyle.SILK_WAVES,
    val soundPack: ConsoleSoundPack = ConsoleSoundPack.TACTILE_CONSOLE
)

val LocalKoreOsTheme = staticCompositionLocalOf { KoreOsThemeConfig() }

private val KoreSurfaceContainerLowest = AmoledBlack
private val KoreSurfaceContainerLow = ObsidianDeck
private val KoreSurfaceContainer = Color(0xFF0F1116)
private val KoreSurfaceContainerHigh = SlateElevated
private val KoreSurfaceContainerHighest = Color(0xFF222631)

private val KoreShapes = Shapes(
    small = CutCornerShape(topEnd = 6.dp, bottomStart = 6.dp),
    medium = RoundedCornerShape(6.dp),
    large = CutCornerShape(topEnd = 12.dp, bottomStart = 12.dp)
)

@Composable
fun KoreDSTheme(
    osAccent: OsThemeAccent = OsThemeAccent.CYAN,
    atmosphericBackdrop: Boolean = true,
    reduceMotion: Boolean = false,
    activeTab: KoreTab? = null,
    perPageThemesEnabled: Boolean = true,
    backdropStyle: ConsoleBackdropStyle = ConsoleBackdropStyle.SILK_WAVES,
    soundPack: ConsoleSoundPack = ConsoleSoundPack.TACTILE_CONSOLE,
    content: @Composable () -> Unit
) {
    val targetAccent = remember(osAccent, activeTab, perPageThemesEnabled) {
        if (perPageThemesEnabled && activeTab != null) {
            accentColorForTab(activeTab)
        } else {
            Color(osAccent.colorHex)
        }
    }
    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
        label = "kore_os_page_accent"
    )
    val colorScheme = remember(accentColor) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = AmoledBlack,
            primaryContainer = accentColor.copy(alpha = 0.22f),
            onPrimaryContainer = TextPrimary,
            secondary = HyperIndigo,
            onSecondary = TextPrimary,
            secondaryContainer = IndigoContainer,
            onSecondaryContainer = TextPrimary,
            tertiary = HardcoreGold,
            onTertiary = AmoledBlack,
            tertiaryContainer = HardcoreGoldContainer,
            onTertiaryContainer = HardcoreGold,
            background = AmoledBlack,
            onBackground = TextPrimary,
            surface = ObsidianDeck,
            onSurface = TextPrimary,
            surfaceVariant = SlateCard,
            onSurfaceVariant = TextSecondary,
            surfaceContainerLowest = KoreSurfaceContainerLowest,
            surfaceContainerLow = KoreSurfaceContainerLow,
            surfaceContainer = KoreSurfaceContainer,
            surfaceContainerHigh = KoreSurfaceContainerHigh,
            surfaceContainerHighest = KoreSurfaceContainerHighest,
            outline = HairlineBorder,
            outlineVariant = HairlineBorder,
            error = AlertCrimson,
            onError = AmoledBlack
        )
    }
    val osThemeConfig = remember(
        accentColor,
        osAccent,
        atmosphericBackdrop,
        reduceMotion,
        perPageThemesEnabled,
        backdropStyle,
        soundPack
    ) {
        KoreOsThemeConfig(
            accent = accentColor,
            accentId = osAccent,
            atmosphericBackdrop = atmosphericBackdrop,
            reduceMotion = reduceMotion,
            perPageThemesEnabled = perPageThemesEnabled,
            backdropStyle = backdropStyle,
            soundPack = soundPack
        )
    }
    CompositionLocalProvider(LocalKoreOsTheme provides osThemeConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = KoreShapes,
            content = content
        )
    }
}
