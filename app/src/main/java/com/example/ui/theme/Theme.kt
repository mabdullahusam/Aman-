package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AmanDarkColorScheme = darkColorScheme(
    primary = StudioGold,
    onPrimary = StudioObsidian,
    primaryContainer = StudioGoldContainerDark,
    onPrimaryContainer = StudioGoldBright,
    secondary = StatusCyan,
    onSecondary = StudioObsidian,
    secondaryContainer = StatusCyanContainer,
    onSecondaryContainer = Color(0xFFD0E9FF),
    tertiary = StatusEmerald,
    onTertiary = StudioObsidian,
    tertiaryContainer = StatusEmeraldContainer,
    onTertiaryContainer = Color(0xFFBDF5D7),
    background = StudioObsidian,
    onBackground = StudioIvory,
    surface = StudioCharcoal,
    onSurface = StudioIvory,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = StudioMutedLight,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioCharcoal,
    surfaceContainer = StudioSurfaceHigh,
    surfaceContainerHigh = StudioSurfaceHighest,
    outline = StudioBorderDark,
    outlineVariant = Color(0xFF252934),
    error = StatusCrimson,
    onError = Color.White,
    errorContainer = StatusCrimsonContainer,
    onErrorContainer = Color(0xFFFFD6D6)
)

private val AmanLightColorScheme = lightColorScheme(
    primary = StudioGoldDeep,
    onPrimary = Color.White,
    primaryContainer = StudioGoldContainerLight,
    onPrimaryContainer = Color(0xFF332100),
    secondary = Color(0xFF1E6799),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6ECFC),
    onSecondaryContainer = Color(0xFF0A2A42),
    tertiary = Color(0xFF1A7A4A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1F4E1),
    onTertiaryContainer = Color(0xFF072E1B),
    background = StudioIvory,
    onBackground = StudioInk,
    surface = Color.White,
    onSurface = StudioInk,
    surfaceVariant = StudioCream,
    onSurfaceVariant = StudioMutedInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = StudioIvory,
    surfaceContainer = StudioCream,
    surfaceContainerHigh = StudioCreamHigh,
    outline = Color(0xFFD2C8B4),
    outlineVariant = Color(0xFFE7DFCF),
    error = Color(0xFFB92C2C),
    onError = Color.White,
    errorContainer = Color(0xFFFDE2E2),
    onErrorContainer = Color(0xFF410B0B)
)

val AmanStudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AmanStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AmanDarkColorScheme else AmanLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AmanStudioTypography,
        shapes = AmanStudioShapes,
        content = content
    )
}
