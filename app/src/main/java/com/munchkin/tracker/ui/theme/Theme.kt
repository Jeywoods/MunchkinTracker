package com.munchkin.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MunchkinColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = Surface,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnBackground,
    secondary = Secondary,
    onSecondary = Surface,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnBackground,
    tertiary = Tertiary,
    onTertiary = Surface,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnBackground,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    surfaceTint = Primary,
    surfaceBright = SurfaceBright,
    surfaceDim = SurfaceVariant,
    surfaceContainerLowest = SurfaceBright,
    surfaceContainerLow = Surface,
    surfaceContainer = Background,
    surfaceContainerHigh = SurfaceVariant,
    surfaceContainerHighest = SurfaceVariant,
    outline = Outline,
    outlineVariant = OutlineBright,
    error = LevelDown,
    onError = Surface,
    errorContainer = PrimaryContainer,
    onErrorContainer = OnBackground,
    inverseSurface = OnBackground,
    inverseOnSurface = Surface,
    scrim = Color(0xFF2A211A)
)

@Composable
fun MunchkinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MunchkinColorScheme,
        typography = MunchkinTypography,
        shapes = MunchkinShapes,
        content = content
    )
}
