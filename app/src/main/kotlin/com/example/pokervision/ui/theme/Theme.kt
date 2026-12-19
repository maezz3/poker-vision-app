package com.example.pokervision.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Светлая тема: тёмно-зелёный «покерный стол» на светлых нейтральных поверхностях.
private val LightColors = lightColorScheme(
    primary = Color(0xFF1B5E49),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEBE0),
    onPrimaryContainer = Color(0xFF06261C),
    inversePrimary = Color(0xFF8FD5B8),
    secondary = Color(0xFF466456),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDAECE3),
    onSecondaryContainer = Color(0xFF10271D),
    tertiary = Color(0xFF3E5F52),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD9E8DF),
    onTertiaryContainer = Color(0xFF0E241A),
    background = Color(0xFFF7F9F8),
    onBackground = Color(0xFF121714),
    surface = Color(0xFFF7F9F8),
    onSurface = Color(0xFF121714),
    surfaceVariant = Color(0xFFE1E9E4),
    onSurfaceVariant = Color(0xFF393F3B),
    surfaceTint = Color(0xFF1B5E49),
    inverseSurface = Color(0xFF2C322F),
    inverseOnSurface = Color(0xFFEDF2EF),
    outline = Color(0xFF69756F),
    outlineVariant = Color(0xFFB8C4BE),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7F9F8),
    surfaceDim = Color(0xFFD3DCD7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F6F3),
    surfaceContainer = Color(0xFFEBF1EE),
    surfaceContainerHigh = Color(0xFFE4ECE8),
    surfaceContainerHighest = Color(0xFFDDE6E1),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

// Тёмная тема: мятный акцент на глубоком графитово-зелёном фоне; текст без прозрачности.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD5B8),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF174D3C),
    onPrimaryContainer = Color(0xFFC9F5E2),
    inversePrimary = Color(0xFF1B5E49),
    secondary = Color(0xFFB6CCC0),
    onSecondary = Color(0xFF22352B),
    secondaryContainer = Color(0xFF2E4238),
    onSecondaryContainer = Color(0xFFE0F2E8),
    tertiary = Color(0xFFA5C7B8),
    onTertiary = Color(0xFF123126),
    tertiaryContainer = Color(0xFF2B4238),
    onTertiaryContainer = Color(0xFFD9EFE4),
    background = Color(0xFF101513),
    onBackground = Color(0xFFE8EEE9),
    surface = Color(0xFF101513),
    onSurface = Color(0xFFE8EEE9),
    surfaceVariant = Color(0xFF34413B),
    onSurfaceVariant = Color(0xFFD0DBD4),
    surfaceTint = Color(0xFF8FD5B8),
    inverseSurface = Color(0xFFE8EEE9),
    inverseOnSurface = Color(0xFF2C322F),
    outline = Color(0xFF93A19A),
    outlineVariant = Color(0xFF4A5750),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF363F3A),
    surfaceDim = Color(0xFF101513),
    surfaceContainerLowest = Color(0xFF0B100E),
    surfaceContainerLow = Color(0xFF161C19),
    surfaceContainer = Color(0xFF1A211E),
    surfaceContainerHigh = Color(0xFF222B27),
    surfaceContainerHighest = Color(0xFF2B3530),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** Тема Material 3 с двумя палитрами (светлая/тёмная) и тремя шрифтами. */
@Composable
fun PokerVisionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = PokerTypography,
        content = content,
    )
}
