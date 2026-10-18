package com.buylater.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---- BuyLater 自然主义设计系统颜色（陶土暖色调）----
// 令牌集中放在 AppColors 上，经 LocalAppColors 按深浅主题提供；
// 下方 App* 顶层 val 均为 @Composable getter，调用点写法不变、自动随主题切换。

/** 应用颜色令牌集：字段与 App* 令牌一一对应，浅色/深色各一份实例。 */
data class AppColors(
    /** 页面背景 */
    val warmBg: Color,
    /** 卡片背景 */
    val cardBg: Color,
    /** 弱强调背景色（pill、hover 等） */
    val subtleBg: Color,
    /** 比 subtle 更淡的占位/禁用背景 */
    val disabledBg: Color,
    /** 主文字 */
    val fg: Color,
    /** 次级文字 */
    val fgSecondary: Color,
    /** 更弱文字 */
    val fgMuted: Color,
    /** 主强调色 */
    val accent: Color,
    /** 深一点的强调色，用于强调状态 */
    val accentStrong: Color,
    /** 边框 */
    val border: Color,
    /** 拖拽条/分割线 */
    val borderSubtle: Color,
    /** 状态点：需要关注 */
    val statusAttention: Color,
    /** 状态点：常规 */
    val statusDot: Color,
    /** 破坏操作（Material error 槽位使用，见 Theme.kt） */
    val destructive: Color,
)

// ---- 浅色原始值 ----

private val LightWarmBg = Color(0xFFFAF7F0)
private val LightCardBg = Color(0xFFFFFDF8)
private val LightSubtleBg = Color(0xFFF1E7DC)
private val LightDisabledBg = Color(0xFFE8DED4)
private val LightFg = Color(0xFF2F2A24)
private val LightFgSecondary = Color(0xFF7C736A)
private val LightFgMuted = Color(0xFF756B61)
private val LightAccent = Color(0xFFC65F3A)
private val LightAccentStrong = Color(0xFFB85C3B)
private val LightBorder = Color(0xFFE5DCD2)
private val LightBorderSubtle = Color(0xFFD8CEC2)
private val LightStatusDot = Color(0xFFB8ADA2)

// ---- 深色原始值：与浅色同一暖色族（陶土/棕灰），亮度反转 ----

private val DarkWarmBg = Color(0xFF1C1915)
private val DarkCardBg = Color(0xFF26231E)
private val DarkSubtleBg = Color(0xFF332D25)
private val DarkDisabledBg = Color(0xFF3D362C)
private val DarkFg = Color(0xFFF5F2ED)
private val DarkFgSecondary = Color(0xFFB8B3AB)
private val DarkFgMuted = Color(0xFFAAA095)
private val DarkAccent = Color(0xFFE08F72)
private val DarkAccentStrong = Color(0xFFE5845C)
private val DarkBorder = Color(0xFF3D3832)
private val DarkBorderSubtle = Color(0xFF312C26)
private val DarkStatusDot = Color(0xFF59524A)

/** 浅色主题令牌集 */
val LightAppColors = AppColors(
    warmBg = LightWarmBg,
    cardBg = LightCardBg,
    subtleBg = LightSubtleBg,
    disabledBg = LightDisabledBg,
    fg = LightFg,
    fgSecondary = LightFgSecondary,
    fgMuted = LightFgMuted,
    accent = LightAccent,
    accentStrong = LightAccentStrong,
    border = LightBorder,
    borderSubtle = LightBorderSubtle,
    statusAttention = LightAccentStrong,
    statusDot = LightStatusDot,
    destructive = LightAccentStrong,
)

/** 深色主题令牌集 */
val DarkAppColors = AppColors(
    warmBg = DarkWarmBg,
    cardBg = DarkCardBg,
    subtleBg = DarkSubtleBg,
    disabledBg = DarkDisabledBg,
    fg = DarkFg,
    fgSecondary = DarkFgSecondary,
    fgMuted = DarkFgMuted,
    accent = DarkAccent,
    accentStrong = DarkAccentStrong,
    border = DarkBorder,
    borderSubtle = DarkBorderSubtle,
    statusAttention = DarkAccentStrong,
    statusDot = DarkStatusDot,
    destructive = DarkAccentStrong,
)

/** 当前主题的颜色令牌集，由 AppTheme 提供；默认浅色。 */
val LocalAppColors = staticCompositionLocalOf { LightAppColors }

// ---- 主题令牌：@Composable getter，读取当前 LocalAppColors ----

/** 页面背景：暖白色 */
val AppWarmBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.warmBg

/** 卡片背景：比背景更暖的米白色 */
val AppCardBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.cardBg

/** 弱强调背景色（pill、hover 等） */
val AppSubtleBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.subtleBg

/** 比 subtle 更淡的占位/禁用背景 */
val AppDisabledBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.disabledBg

/** 主文字：深棕灰 */
val AppFg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fg

/** 次级文字：灰褐色 */
val AppFgSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgSecondary

/** 更弱文字：淡灰褐 */
val AppFgMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgMuted

/** 主强调色：陶土色 */
val AppAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accent

/** 深一点的强调色，用于强调状态 */
val AppAccentStrong: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentStrong

/** 边框：暖灰 */
val AppBorder: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.border

/** 拖拽条/分割线：更淡的暖灰 */
val AppBorderSubtle: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.borderSubtle

/** 状态点：需要关注 */
val AppStatusAttention: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.statusAttention

/** 状态点：常规 */
val AppStatusDot: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.statusDot
