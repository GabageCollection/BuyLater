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
    surfaceContainerLow = BuyLaterSurface,
    onBackground = BuyLaterFg,
    onSurface = BuyLaterFg,
    onSurfaceVariant = BuyLaterMuted,
    outline = BuyLaterDivider,
    outlineVariant = BuyLaterDivider,
)

private val DarkColorScheme = darkColorScheme(
    primary = BuyLaterAccent,
    onPrimary = BuyLaterAccentOn,
    background = Color(0xFF1D1D1F),
    surface = Color(0xFF2A2A2C),
    onBackground = Color(0xFFF5F5F7),
    onSurface = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFFA1A1A6),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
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
