package com.kosh.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme

private val LightColors = lightColorScheme(
    primary = Emerald,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBEBD3),
    onSecondaryContainer = Color(0xFF4A3408),
    tertiary = Color(0xFF3D7FD4),
    background = Paper,
    onBackground = Ink,
    surface = OffWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEEF3F0),
    onSurfaceVariant = InkSoft,
    outline = CardBorder,
    outlineVariant = CardBorder,
    error = Negative,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = EmeraldSoft,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF0B4C3E),
    onPrimaryContainer = EmeraldContainer,
    secondary = Gold,
    onSecondary = Color(0xFF3A2A06),
    secondaryContainer = Color(0xFF4A3408),
    onSecondaryContainer = Color(0xFFFBEBD3),
    tertiary = Color(0xFF8AB4F8),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSoft,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFE88A85),
    onError = Color(0xFF3B0A08)
)

@Composable
fun KoshTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
