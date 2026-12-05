package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DealFixLightColorScheme = lightColorScheme(
    primary = BharatTeal,
    onPrimary = BharatSurface,
    primaryContainer = BharatTealLight,
    onPrimaryContainer = BharatTealDark,
    secondary = BharatSaffron,
    onSecondary = BharatSurface,
    secondaryContainer = BharatSaffronLight,
    onSecondaryContainer = BharatTextPrimary,
    tertiary = BharatGold,
    onTertiary = BharatSurface,
    background = BharatCream,
    onBackground = BharatTextPrimary,
    surface = BharatSurface,
    onSurface = BharatTextPrimary,
    surfaceVariant = BharatSurfaceVariant,
    onSurfaceVariant = BharatTextSecondary,
    outline = BharatOutline,
    error = StatusDeletedRed,
    onError = BharatSurface
)

private val DealFixDarkColorScheme = darkColorScheme(
    primary = BharatTealGlow,
    onPrimary = ObsidianBg,
    primaryContainer = BharatTealDeepContainer,
    onPrimaryContainer = BharatTealLight,
    secondary = BharatSaffronGlow,
    onSecondary = ObsidianBg,
    secondaryContainer = BharatSaffronDeepContainer,
    onSecondaryContainer = BharatSaffronLight,
    tertiary = BharatGold,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = DarkTextPrimary,
    surface = ObsidianSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = ObsidianOutline,
    error = StatusDeletedRed,
    onError = DarkTextPrimary
)

val DealFixShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun DealFixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DealFixDarkColorScheme else DealFixLightColorScheme,
        typography = DealFixTypography,
        shapes = DealFixShapes,
        content = content
    )
}
