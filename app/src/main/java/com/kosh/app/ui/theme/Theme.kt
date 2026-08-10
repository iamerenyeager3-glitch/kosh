package com.kosh.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Accent themes. The `key` is what gets persisted in settings.
 * Each accent keeps the same layout but shifts the primary/secondary hues.
 */
enum class Accent(val key: String, val displayName: String, val dot: Color) {
    EMERALD("emerald", "Emerald", Color(0xFF0E7C66)),
    GOLD("gold", "Gold", Color(0xFFB97A18)),
    INDIGO("indigo", "Indigo", Color(0xFF4A5FC7)),
    ROSE("rose", "Rose", Color(0xFFC2405F)),
    OCEAN("ocean", "Ocean", Color(0xFF0F7B8C));

    companion object {
        fun fromKey(key: String): Accent = entries.firstOrNull { it.key == key } ?: EMERALD
    }
}

private data class AccentColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color
)

private val accentPalettes: Map<Accent, AccentColors> = mapOf(
    Accent.EMERALD to AccentColors(
        primary = Emerald, onPrimary = Color.White,
        primaryContainer = EmeraldContainer, onPrimaryContainer = OnEmeraldContainer,
        secondary = GoldDark, onSecondary = Color.White,
        secondaryContainer = Color(0xFFFBEBD3), onSecondaryContainer = Color(0xFF4A3408),
        darkPrimary = EmeraldSoft, darkOnPrimary = DarkOnPrimary,
        darkPrimaryContainer = Color(0xFF0B4C3E), darkOnPrimaryContainer = EmeraldContainer,
        darkSecondary = Gold, darkOnSecondary = Color(0xFF3A2A06),
        darkSecondaryContainer = Color(0xFF4A3408), darkOnSecondaryContainer = Color(0xFFFBEBD3)
    ),
    Accent.GOLD to AccentColors(
        primary = Color(0xFFB97A18), onPrimary = Color.White,
        primaryContainer = Color(0xFFFBEBD3), onPrimaryContainer = Color(0xFF4A3408),
        secondary = Color(0xFF0E7C66), onSecondary = Color.White,
        secondaryContainer = Color(0xFFD9F2EA), onSecondaryContainer = Color(0xFF073C31),
        darkPrimary = Color(0xFFE8B55C), darkOnPrimary = Color(0xFF3A2A06),
        darkPrimaryContainer = Color(0xFF4A3408), darkOnPrimaryContainer = Color(0xFFFBEBD3),
        darkSecondary = Color(0xFF7FD8BE), darkOnSecondary = Color(0xFF03382C),
        darkSecondaryContainer = Color(0xFF0B4C3E), darkOnSecondaryContainer = Color(0xFFD9F2EA)
    ),
    Accent.INDIGO to AccentColors(
        primary = Color(0xFF4A5FC7), onPrimary = Color.White,
        primaryContainer = Color(0xFFE1E6FB), onPrimaryContainer = Color(0xFF232F77),
        secondary = Color(0xFF7A5BC3), onSecondary = Color.White,
        secondaryContainer = Color(0xFFEFE8FB), onSecondaryContainer = Color(0xFF45297C),
        darkPrimary = Color(0xFFA6B4F5), darkOnPrimary = Color(0xFF1B2466),
        darkPrimaryContainer = Color(0xFF333F9E), darkOnPrimaryContainer = Color(0xFFE1E6FB),
        darkSecondary = Color(0xFFC9A8F0), darkOnSecondary = Color(0xFF3A205F),
        darkSecondaryContainer = Color(0xFF542F9E), darkOnSecondaryContainer = Color(0xFFEFE8FB)
    ),
    Accent.ROSE to AccentColors(
        primary = Color(0xFFC2405F), onPrimary = Color.White,
        primaryContainer = Color(0xFFFBE1E8), onPrimaryContainer = Color(0xFF7A1F38),
        secondary = Color(0xFF3D7FD4), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE1EDFC), onSecondaryContainer = Color(0xFF1F4C8A),
        darkPrimary = Color(0xFFF2A1B5), darkOnPrimary = Color(0xFF5E1428),
        darkPrimaryContainer = Color(0xFF8E2B46), darkOnPrimaryContainer = Color(0xFFFBE1E8),
        darkSecondary = Color(0xFF8AB4F8), darkOnSecondary = Color(0xFF173C75),
        darkSecondaryContainer = Color(0xFF234B8E), darkOnSecondaryContainer = Color(0xFFE1EDFC)
    ),
    Accent.OCEAN to AccentColors(
        primary = Color(0xFF0F7B8C), onPrimary = Color.White,
        primaryContainer = Color(0xFFD5EEF2), onPrimaryContainer = Color(0xFF07424E),
        secondary = Color(0xFFE07B39), onSecondary = Color.White,
        secondaryContainer = Color(0xFFFBE8D9), onSecondaryContainer = Color(0xFF7A3E10),
        darkPrimary = Color(0xFF6FC7D6), darkOnPrimary = Color(0xFF06323C),
        darkPrimaryContainer = Color(0xFF0C5563), darkOnPrimaryContainer = Color(0xFFD5EEF2),
        darkSecondary = Color(0xFFF0A36B), darkOnSecondary = Color(0xFF4A2A08),
        darkSecondaryContainer = Color(0xFF7A3E10), darkOnSecondaryContainer = Color(0xFFFBE8D9)
    )
)

private val BaseLight = lightColorScheme(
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

private val BaseDark = darkColorScheme(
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
    darkTheme: Boolean? = null,
    accent: Accent = Accent.EMERALD,
    content: @Composable () -> Unit
) {
    val dark = darkTheme ?: isSystemInDarkTheme()
    val ac = accentPalettes[accent] ?: accentPalettes.getValue(Accent.EMERALD)
    val scheme = if (dark) {
        BaseDark.copy(
            primary = ac.darkPrimary,
            onPrimary = ac.darkOnPrimary,
            primaryContainer = ac.darkPrimaryContainer,
            onPrimaryContainer = ac.darkOnPrimaryContainer,
            secondary = ac.darkSecondary,
            onSecondary = ac.darkOnSecondary,
            secondaryContainer = ac.darkSecondaryContainer,
            onSecondaryContainer = ac.darkOnSecondaryContainer
        )
    } else {
        BaseLight.copy(
            primary = ac.primary,
            onPrimary = ac.onPrimary,
            primaryContainer = ac.primaryContainer,
            onPrimaryContainer = ac.onPrimaryContainer,
            secondary = ac.secondary,
            onSecondary = ac.onSecondary,
            secondaryContainer = ac.secondaryContainer,
            onSecondaryContainer = ac.onSecondaryContainer
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        content = content
    )
}
