package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CecyteLightColorScheme = lightColorScheme(
    primary = CecyteEmerald,
    onPrimary = Color.White,
    primaryContainer = CecyteEmeraldContainer,
    onPrimaryContainer = CecyteEmeraldDark,
    secondary = CecyteAmber,
    onSecondary = Color.White,
    secondaryContainer = CecyteAmberContainer,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = CecyteApproved,
    onTertiary = Color.White,
    background = CecyteSurfaceBg,
    onBackground = CecyteInk,
    surface = CecyteCardSurface,
    onSurface = CecyteInk,
    surfaceVariant = CecyteSurfaceVariant,
    onSurfaceVariant = CecyteMutedInk,
    outline = CecyteOutline,
    error = CecyteRejected,
    onError = Color.White,
    errorContainer = CecyteRejectedBg,
    onErrorContainer = CecyteRejectedText
)

private val CecyteDarkColorScheme = darkColorScheme(
    primary = CecyteEmeraldBright,
    onPrimary = Color(0xFF002114),
    primaryContainer = Color(0xFF005231),
    onPrimaryContainer = CecyteEmeraldContainer,
    secondary = CecyteAmberBright,
    onSecondary = Color(0xFF2E1500),
    secondaryContainer = Color(0xFF5A2C00),
    onSecondaryContainer = CecyteAmberContainer,
    tertiary = CecyteEmeraldBright,
    onTertiary = Color(0xFF002114),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
fun CecytePortalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CecyteDarkColorScheme else CecyteLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
