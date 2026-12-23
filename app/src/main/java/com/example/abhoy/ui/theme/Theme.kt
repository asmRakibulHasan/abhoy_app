package com.example.abhoy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2E0E7),
    onPrimaryContainer = Color(0xFF0C2B38),
    secondary = Green,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EEE0),
    onSecondaryContainer = Color(0xFF10401F),
    tertiary = Navy,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE2EFFE),
    onTertiaryContainer = Color(0xFF14284A),
    background = Color(0xFFECF0F4),
    onBackground = Color(0xFF101426),
    surface = Color.White,
    onSurface = Color(0xFF101426),
    surfaceVariant = Color(0xFFE3E9EE),
    onSurfaceVariant = Color(0xFF555A63),
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color(0xFFF3F6F9),
    surfaceContainerHighest = Color(0xFFE3E9EE),
    outline = Color(0xFF7B828C),
    outlineVariant = Color(0xFFD3D9E0),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FCDE6),
    onPrimary = Color(0xFF003547),
    primaryContainer = Color(0xFF1D3F4E),
    onPrimaryContainer = Color(0xFFCBE8F5),
    secondary = Color(0xFF7FD69A),
    onSecondary = Color(0xFF00391A),
    secondaryContainer = Color(0xFF1C4A2D),
    onSecondaryContainer = Color(0xFFC8F2D4),
    tertiary = Color(0xFFADC6FF),
    onTertiary = Color(0xFF002E69),
    tertiaryContainer = Color(0xFF22344F),
    onTertiaryContainer = Color(0xFFD9E5FF),
    background = Color(0xFF101418),
    onBackground = Color(0xFFE3E7EB),
    surface = Color(0xFF1B2126),
    onSurface = Color(0xFFE3E7EB),
    surfaceVariant = Color(0xFF2A333A),
    onSurfaceVariant = Color(0xFFB4BDC6),
    surfaceContainer = Color(0xFF1B2126),
    surfaceContainerLow = Color(0xFF1B2126),
    surfaceContainerHigh = Color(0xFF232B31),
    surfaceContainerHighest = Color(0xFF2A333A),
    outline = Color(0xFF8A949D),
    outlineVariant = Color(0xFF3A454D),
)

@Composable
fun AbhoyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
