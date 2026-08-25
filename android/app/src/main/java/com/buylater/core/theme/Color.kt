package com.buylater.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---- BuyLater 自然主义设计系统颜色（Claude 风格暖色调）----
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
    /** 标题文字 */
    val fgTitle: Color,
    /** 次级文字 */
    val fgSecondary: Color,
    /** 更弱文字 */
    val fgMuted: Color,
    /** 最弱文字/图标未选中 */
    val fgTertiary: Color,
    /** 主强调色 */
    val accent: Color,
    /** 深一点的强调色，用于强调状态 */
    val accentStrong: Color,
    /** 边框 */
    val border: Color,
    /** 拖拽条/分割线 */
    val borderSubtle: Color,
    /** 极淡阴影：仅用于提升层级 */
    val shadow: Color,
    /** 状态点：需要关注 */
    val statusAttention: Color,
    /** 状态点：常规 */
    val statusDot: Color,
    /** 成功/完成态 */
    val success: Color,
    /** 破坏操作 */
    val destructive: Color,
    /** 当前令牌集是否为深色主题（供状态色映射等按明暗取色） */
    val isDark: Boolean,
)

// ---- 浅色原始值（仅用于构造 LightAppColors）----

private val LightWarmBg = Color(0xFFFAF7F0)
private val LightCardBg = Color(0xFFFFFDF8)
private val LightSubtleBg = Color(0xFFF1E7DC)
private val LightDisabledBg = Color(0xFFE8DED4)
private val LightFg = Color(0xFF2F2A24)
private val LightFgTitle = Color(0xFF3A332C)
private val LightFgSecondary = Color(0xFF7C736A)
private val LightFgMuted = Color(0xFF9A9188)
private val LightFgTertiary = Color(0xFFB6ADA3)
private val LightAccent = Color(0xFFC65F3A)
private val LightAccentStrong = Color(0xFFB85C3B)
private val LightBorder = Color(0xFFE5DCD2)
private val LightBorderSubtle = Color(0xFFD8CEC2)
private val LightShadow = Color(0xFF2F2A24).copy(alpha = 0.05f)
private val LightStatusDot = Color(0xFFB8ADA2)

// ---- 暗色原始值：与浅色同一暖色族（陶土/棕灰），亮度反转 ----

/** 页面背景：深棕黑 */
val AppDarkBg = Color(0xFF1C1915)

/** 卡片背景：比背景略亮的深棕 */
val AppDarkCardBg = Color(0xFF26231E)

/** 弱强调背景色（pill、hover 等） */
val AppDarkSubtleBg = Color(0xFF332D25)

/** 占位/禁用背景 */
val AppDarkDisabledBg = Color(0xFF3D362C)

/** 主文字：暖白 */
val AppDarkFg = Color(0xFFF5F2ED)

/** 标题文字：比主文字略暖 */
val AppDarkFgTitle = Color(0xFFEDE7DC)

/** 次级文字：浅灰褐 */
val AppDarkFgSecondary = Color(0xFFB8B3AB)

/** 更弱文字 */
val AppDarkFgMuted = Color(0xFF8E867B)

/** 最弱文字/图标未选中 */
val AppDarkFgTertiary = Color(0xFF6B645A)

/** 主强调色：亮陶土色（深底上保持辨识度） */
val AppDarkAccent = Color(0xFFE08F72)

/** 更饱和的陶土色，用于强调状态 */
val AppDarkAccentStrong = Color(0xFFE5845C)

/** 边框：暗暖灰 */
val AppDarkBorder = Color(0xFF3D3832)

/** 拖拽条/分割线：更贴近背景的暗灰 */
val AppDarkBorderSubtle = Color(0xFF312C26)

/** 阴影：暗色下用纯黑低透明度 */
val AppDarkShadow = Color(0xFF000000).copy(alpha = 0.24f)

/** 状态点：常规 */
val AppDarkStatusDot = Color(0xFF59524A)

/** 浅色主题令牌集 */
val LightAppColors = AppColors(
    isDark = false,
    warmBg = LightWarmBg,
    cardBg = LightCardBg,
    subtleBg = LightSubtleBg,
    disabledBg = LightDisabledBg,
    fg = LightFg,
    fgTitle = LightFgTitle,
    fgSecondary = LightFgSecondary,
    fgMuted = LightFgMuted,
    fgTertiary = LightFgTertiary,
    accent = LightAccent,
    accentStrong = LightAccentStrong,
    border = LightBorder,
    borderSubtle = LightBorderSubtle,
    shadow = LightShadow,
    statusAttention = LightAccentStrong,
    statusDot = LightStatusDot,
    success = LightFg,
    destructive = LightAccentStrong,
)

/** 深色主题令牌集 */
val DarkAppColors = AppColors(
    isDark = true,
    warmBg = AppDarkBg,
    cardBg = AppDarkCardBg,
    subtleBg = AppDarkSubtleBg,
    disabledBg = AppDarkDisabledBg,
    fg = AppDarkFg,
    fgTitle = AppDarkFgTitle,
    fgSecondary = AppDarkFgSecondary,
    fgMuted = AppDarkFgMuted,
    fgTertiary = AppDarkFgTertiary,
    accent = AppDarkAccent,
    accentStrong = AppDarkAccentStrong,
    border = AppDarkBorder,
    borderSubtle = AppDarkBorderSubtle,
    shadow = AppDarkShadow,
    statusAttention = AppDarkAccentStrong,
    statusDot = AppDarkStatusDot,
    success = AppDarkFg,
    destructive = AppDarkAccentStrong,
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

/** 标题文字：深棕 */
val AppFgTitle: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgTitle

/** 次级文字：灰褐色 */
val AppFgSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgSecondary

/** 更弱文字：淡灰褐 */
val AppFgMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgMuted

/** 最弱文字/图标未选中：暖灰 */
val AppFgTertiary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgTertiary

/** 主强调色：陶土色 */
val AppAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accent

/** 深一点的陶土色，用于强调状态 */
val AppAccentStrong: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentStrong

/** 边框：暖灰 */
val AppBorder: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.border

/** 拖拽条/分割线：更淡的暖灰 */
val AppBorderSubtle: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.borderSubtle

/** 极淡阴影：仅用于提升层级 */
val AppShadow: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.shadow

/** 状态点：需要关注 */
val AppStatusAttention: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.statusAttention

/** 状态点：常规 */
val AppStatusDot: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.statusDot

/** 成功/完成态：深棕灰 */
val AppSuccess: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.success

/** 破坏操作：陶土色 */
val AppDestructive: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.destructive
