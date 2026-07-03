package com.buylater.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private fun baseColorScheme(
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
) = lightColorScheme(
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
    background = AppWarmBg,
    surface = AppCardBg,
    surfaceVariant = AppSubtleBg,
    onBackground = AppFg,
    onSurface = AppFg,
    onSurfaceVariant = AppFgSecondary,
    outline = AppBorder,
    accent = AppAccent,
    accentContainerAlpha = 0.12f,
    error = AppDestructive,
    errorContainerAlpha = 0.12f,
    onError = AppCardBg,
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // 当前仅实现浅色主题；深色主题保持结构占位。
    val colorScheme = LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
