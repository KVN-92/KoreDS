package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.local.OsThemeAccent

@Immutable
data class KoreOsThemeConfig(
    val accent: Color = KoreCyan,
    val accentId: OsThemeAccent = OsThemeAccent.CYAN,
    val atmosphericBackdrop: Boolean = true,
    val reduceMotion: Boolean = false
)

val LocalKoreOsTheme = staticCompositionLocalOf { KoreOsThemeConfig() }

private val KoreSurfaceContainerLowest = AmoledBlack
private val KoreSurfaceContainerLow = ObsidianDeck
private val KoreSurfaceContainer = Color(0xFF0E131F)
private val KoreSurfaceContainerHigh = SlateElevated
private val KoreSurfaceContainerHighest = Color(0xFF21293B)

private val KoreShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun KoreDSTheme(
    osAccent: OsThemeAccent = OsThemeAccent.CYAN,
    atmosphericBackdrop: Boolean = true,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val accentColor = remember(osAccent) { Color(osAccent.colorHex) }
    val colorScheme = remember(osAccent, accentColor) {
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
    val osThemeConfig = remember(accentColor, osAccent, atmosphericBackdrop, reduceMotion) {
        KoreOsThemeConfig(
            accent = accentColor,
            accentId = osAccent,
            atmosphericBackdrop = atmosphericBackdrop,
            reduceMotion = reduceMotion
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

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    KoreDSTheme(content = content)
}
