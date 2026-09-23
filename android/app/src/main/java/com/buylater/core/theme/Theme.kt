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
    surfaceContainerLow: Color,
    surfaceContainerHigh: Color,
    surfaceContainerHighest: Color,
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
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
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

// M3 surfaceContainer 家族：读它的是 M3 组件自身（AlertDialog、DatePicker 等容器），
// 业务代码仍用 AppCardBg/AppSubtleBg 等令牌。不映射会回落到 M3 默认的中性灰紫，与陶土暖色系冲突。
private val LightSurfaceContainerLow = Color(0xFFFFFDF8)
private val LightSurfaceContainerHigh = Color(0xFFFBF6EE)
private val LightSurfaceContainerHighest = Color(0xFFF6F0E5)

private val DarkSurfaceContainerLow = Color(0xFF26231E)
private val DarkSurfaceContainerHigh = Color(0xFF2E2A24)
private val DarkSurfaceContainerHighest = Color(0xFF37322A)

private val LightColorScheme = baseColorScheme(
    dark = false,
    background = LightAppColors.warmBg,
    surface = LightAppColors.cardBg,
    surfaceVariant = LightAppColors.subtleBg,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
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
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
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
