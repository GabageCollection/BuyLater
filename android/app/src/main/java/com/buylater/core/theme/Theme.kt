package com.buylater.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private fun baseColorScheme(
    dark: Boolean,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onBackground: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    outline: Color,
    accent: Color,
    accentContainerAlpha: Float,
    error: Color,
    errorContainerAlpha: Float,
    onError: Color,
) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = onBackground,
    onPrimary = surface,

    secondary = onSurfaceVariant,
    onSecondary = surface,

    background = background,
    surface = surface,
    surfaceVariant = surfaceVariant,
    onBackground = onBackground,
    onSurface = onSurface,
    onSurfaceVariant = onSurfaceVariant,
    outline = outline,
    outlineVariant = outline,

    tertiary = accent,
    onTertiary = surface,
    tertiaryContainer = accent.copy(alpha = accentContainerAlpha),
    onTertiaryContainer = accent,

    primaryContainer = surfaceVariant,
    onPrimaryContainer = onBackground,

    error = error,
    errorContainer = error.copy(alpha = errorContainerAlpha),
    onError = onError,
    onErrorContainer = error,
)

private val LightColorScheme = baseColorScheme(
    dark = false,
    background = LightAppColors.warmBg,
    surface = LightAppColors.cardBg,
    surfaceVariant = LightAppColors.subtleBg,
    onBackground = LightAppColors.fg,
    onSurface = LightAppColors.fg,
    onSurfaceVariant = LightAppColors.fgSecondary,
    outline = LightAppColors.border,
    accent = LightAppColors.accent,
    accentContainerAlpha = 0.12f,
    error = LightAppColors.destructive,
    errorContainerAlpha = 0.12f,
    onError = LightAppColors.cardBg,
)

private val DarkColorScheme = baseColorScheme(
    dark = true,
    background = DarkAppColors.warmBg,
    surface = DarkAppColors.cardBg,
    surfaceVariant = DarkAppColors.subtleBg,
    onBackground = DarkAppColors.fg,
    onSurface = DarkAppColors.fg,
    onSurfaceVariant = DarkAppColors.fgSecondary,
    outline = DarkAppColors.border,
    accent = DarkAppColors.accent,
    accentContainerAlpha = 0.28f,
    error = DarkAppColors.destructive,
    errorContainerAlpha = 0.28f,
    onError = DarkAppColors.warmBg,
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val appColors = if (darkTheme) DarkAppColors else LightAppColors

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
