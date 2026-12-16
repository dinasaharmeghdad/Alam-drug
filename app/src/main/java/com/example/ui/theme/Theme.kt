package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val DarkColorScheme = darkColorScheme(
    primary = DarkSkyBlueDrop,
    onPrimary = Color(0xFF062544),
    primaryContainer = Color(0xFF1A3A60),
    onPrimaryContainer = Color(0xFFD6E6FF),
    secondary = DarkAmberDrop,
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = Color(0xFF4D3211),
    onSecondaryContainer = Color(0xFFFFDDB3),
    tertiary = DarkVioletDrop,
    onTertiary = Color(0xFF2B135E),
    tertiaryContainer = Color(0xFF3D2770),
    onTertiaryContainer = Color(0xFFE9DDFF),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = DarkError,
    onError = Color(0xFF4A0A05)
)

private val LightColorScheme = lightColorScheme(
    primary = SkyBlueDrop,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEAFF),
    onPrimaryContainer = Color(0xFF0A3061),
    secondary = AmberDrop,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEBD2),
    onSecondaryContainer = Color(0xFF5A3400),
    tertiary = VioletDrop,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE5FF),
    onTertiaryContainer = Color(0xFF381B78),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = LightError,
    onError = Color.White
)

object DropColors {
    @Composable
    fun artificialTears(): Color = if (isSystemInDarkTheme()) DarkSkyBlueDrop else SkyBlueDrop

    @Composable
    fun clobiotic(): Color = if (isSystemInDarkTheme()) DarkAmberDrop else AmberDrop

    @Composable
    fun betazonate(): Color = if (isSystemInDarkTheme()) DarkVioletDrop else VioletDrop

    @Composable
    fun meal(): Color = if (isSystemInDarkTheme()) DarkEmeraldMeal else EmeraldMeal
}

@Composable
fun GhatrehYarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
