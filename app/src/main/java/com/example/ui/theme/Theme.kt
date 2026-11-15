package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF282C3D),
    onPrimaryContainer = Color.White,
    secondary = MockupKpiMint,
    onSecondary = Color.Black,
    background = MockupDarkBackground,
    onBackground = Color(0xFFF1F3F9),
    surface = Color(0xFF181B26),
    onSurface = Color(0xFFF1F3F9),
    surfaceVariant = Color(0xFF222636),
    onSurfaceVariant = Color(0xFFA0A6B8),
    outline = Color(0xFF33384A)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF141720),
    onPrimary = Color.White,
    primaryContainer = MockupHeroLavender,
    onPrimaryContainer = MockupHeroText,
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    background = MockupAppBackground,
    onBackground = MockupTextDark,
    surface = Color.White,
    onSurface = MockupTextDark,
    surfaceVariant = Color(0xFFEDEBF5),
    onSurfaceVariant = MockupTextSecondary,
    outline = MockupPillBorder
)

@Composable
fun CRMNiagaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
