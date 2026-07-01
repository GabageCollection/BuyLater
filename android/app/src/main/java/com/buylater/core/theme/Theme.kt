package com.buylater.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = BuyLaterAccent,
    onPrimary = BuyLaterAccentOn,

    background = BuyLaterBg,
    surface = BuyLaterCard,
    surfaceVariant = BuyLaterSurface,
    onBackground = BuyLaterFg,
    onSurface = BuyLaterFg,
    onSurfaceVariant = BuyLaterMuted,
    outline = BuyLaterDivider,
    outlineVariant = BuyLaterDivider,
    primaryContainer = BuyLaterAccentBg,
    onPrimaryContainer = BuyLaterAccent,
    error = BuyLaterDestructive,
    errorContainer = BuyLaterDestructive.copy(alpha = 0.12f),
    onError = Color.White,
    onErrorContainer = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = BuyLaterAccent,
    onPrimary = BuyLaterAccentOn,

    background = Color(0xFF1D1D1F),
    surface = Color(0xFF2A2A2C),
    surfaceVariant = Color(0xFF2C2C2E),
    onBackground = Color(0xFFF5F5F7),
    onSurface = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFFA1A1A6),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
    primaryContainer = BuyLaterAccent.copy(alpha = 0.2f),
    onPrimaryContainer = BuyLaterAccent,
    error = BuyLaterDestructive,
    errorContainer = BuyLaterDestructive.copy(alpha = 0.2f),
    onError = Color.White,
    onErrorContainer = Color.White,
)

@Composable
fun BuyLaterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BuyLaterTypography,
        shapes = AppShapes,
        content = content,
    )
}
