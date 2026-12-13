package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KinoDarkColorScheme = darkColorScheme(
    primary = KinoGold,
    onPrimary = KinoObsidian,
    primaryContainer = KinoGoldMuted,
    onPrimaryContainer = KinoGoldSoft,
    secondary = KinoAzure,
    onSecondary = Color.White,
    secondaryContainer = KinoAzureContainer,
    onSecondaryContainer = KinoAzureSoft,
    tertiary = KinoEmerald,
    onTertiary = Color.White,
    background = KinoObsidian,
    onBackground = KinoTextPrimary,
    surface = KinoMidnight,
    onSurface = KinoTextPrimary,
    surfaceVariant = KinoSurface,
    onSurfaceVariant = KinoTextSecondary,
    surfaceContainerLowest = KinoObsidian,
    surfaceContainerLow = KinoMidnight,
    surfaceContainer = KinoSurface,
    surfaceContainerHigh = KinoSurfaceElevated,
    surfaceContainerHighest = KinoSurfaceBright,
    outline = KinoOutline,
    outlineVariant = KinoOutline.copy(alpha = 0.6f),
    error = KinoLiveRed,
    onError = Color.White
)

private val KinoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KinoKhvyliaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KinoDarkColorScheme,
        typography = KinoTypography,
        shapes = KinoShapes,
        content = content
    )
}
