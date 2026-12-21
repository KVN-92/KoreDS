package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KoreAmoledColorScheme = darkColorScheme(
    primary = KoreCyan,
    onPrimary = AmoledBlack,
    primaryContainer = KoreCyanDim,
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
    surfaceContainerHigh = SlateElevated,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = AlertCrimson,
    onError = AmoledBlack
)

private val KoreShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun KoreDSTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KoreAmoledColorScheme,
        typography = Typography,
        shapes = KoreShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    KoreDSTheme(content = content)
}

