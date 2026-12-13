package com.buylater.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---- BuyLater 瑞士工具风设计系统颜色（方向 A：清爽极简 + 双轨语义色）----
// 令牌集中放在 AppColors 上，经 LocalAppColors 按深浅主题提供；
// 下方 App* 顶层 val 均为 @Composable getter，自动随深浅主题切换。

/** 应用颜色令牌集：浅色 / 深色各一份实例。 */
data class AppColors(
    /** 页面背景 */
    val warmBg: Color,
    /** 分组卡片背景 */
    val cardBg: Color,
    /** 弱强调背景色（pill、次级块等） */
    val subtleBg: Color,
    /** 占位 / 禁用背景 */
    val disabledBg: Color,
    /** 主文字 */
    val fg: Color,
    /** 次级文字 */
    val fgSecondary: Color,
    /** 更弱文字 */
    val fgMuted: Color,
    /** 主强调色（默认映射至「再想想」暖琥珀） */
    val accent: Color,
    /** 强强调色 */
    val accentStrong: Color,
    /** 「需要买」轨道语义色（深松绿） */
    val needAccent: Color,
    /** 「需要买」浅底色 */
    val needSubtleBg: Color,
    /** 「再想想」轨道语义色（暖琥珀） */
    val wantAccent: Color,
    /** 「再想想」浅底色 */
    val wantSubtleBg: Color,
    /** 边框 */
    val border: Color,
    /** 组内分割线 / 拖拽条 */
    val borderSubtle: Color,
    /** 状态点：需要关注 */
    val statusAttention: Color,
    /** 状态点：常规 */
    val statusDot: Color,
    /** 破坏/危险操作 */
    val destructive: Color,
)

// ---- 浅色原始值（方向 A：极淡冷灰白 + 纯白分组卡 + 深松绿/暖琥珀双语义）----

private val LightBg = Color(0xFFF7F8FA)
private val LightCardBg = Color(0xFFFFFFFF)
private val LightSubtleBg = Color(0xFFEEF1F5)
private val LightDisabledBg = Color(0xFFE4E8EF)
private val LightFg = Color(0xFF181A1F)
private val LightFgSecondary = Color(0xFF5A606B)
private val LightFgMuted = Color(0xFF838A96)
private val LightNeedAccent = Color(0xFF2E6F5E)
private val LightNeedSubtleBg = Color(0xFFE8F3EF)
private val LightWantAccent = Color(0xFFD96B38)
private val LightWantAccentStrong = Color(0xFFC25827)
private val LightWantSubtleBg = Color(0xFFFDF0E9)
private val LightBorder = Color(0xFFE6E9EF)
private val LightBorderSubtle = Color(0xFFEEF1F5)
private val LightStatusDot = Color(0xFFB8BFC9)
private val LightDestructive = Color(0xFFC94A4A)

// ---- 深色原始值（方向 A：深石板黑 + 亮松绿/亮琥珀双语义）----

private val DarkBg = Color(0xFF111317)
private val DarkCardBg = Color(0xFF1B1E24)
private val DarkSubtleBg = Color(0xFF242830)
private val DarkDisabledBg = Color(0xFF2E3440)
private val DarkFg = Color(0xFFF2F4F7)
private val DarkFgSecondary = Color(0xFFA6ADB9)
private val DarkFgMuted = Color(0xFF7B8494)
private val DarkNeedAccent = Color(0xFF5BB49C)
private val DarkNeedSubtleBg = Color(0xFF1B322C)
private val DarkWantAccent = Color(0xFFEE8D5E)
private val DarkWantAccentStrong = Color(0xFFF29B70)
private val DarkWantSubtleBg = Color(0xFF34221A)
private val DarkBorder = Color(0xFF2A2F3A)
private val DarkBorderSubtle = Color(0xFF222630)
private val DarkStatusDot = Color(0xFF565E6D)
private val DarkDestructive = Color(0xFFE57373)

/** 浅色主题令牌集 */
val LightAppColors = AppColors(
    warmBg = LightBg,
    cardBg = LightCardBg,
    subtleBg = LightSubtleBg,
    disabledBg = LightDisabledBg,
    fg = LightFg,
    fgSecondary = LightFgSecondary,
    fgMuted = LightFgMuted,
    accent = LightWantAccent,
    accentStrong = LightWantAccentStrong,
    needAccent = LightNeedAccent,
    needSubtleBg = LightNeedSubtleBg,
    wantAccent = LightWantAccent,
    wantSubtleBg = LightWantSubtleBg,
    border = LightBorder,
    borderSubtle = LightBorderSubtle,
    statusAttention = LightWantAccentStrong,
    statusDot = LightStatusDot,
    destructive = LightDestructive,
)

/** 深色主题令牌集 */
val DarkAppColors = AppColors(
    warmBg = DarkBg,
    cardBg = DarkCardBg,
    subtleBg = DarkSubtleBg,
    disabledBg = DarkDisabledBg,
    fg = DarkFg,
    fgSecondary = DarkFgSecondary,
    fgMuted = DarkFgMuted,
    accent = DarkWantAccent,
    accentStrong = DarkWantAccentStrong,
    needAccent = DarkNeedAccent,
    needSubtleBg = DarkNeedSubtleBg,
    wantAccent = DarkWantAccent,
    wantSubtleBg = DarkWantSubtleBg,
    border = DarkBorder,
    borderSubtle = DarkBorderSubtle,
    statusAttention = DarkWantAccentStrong,
    statusDot = DarkStatusDot,
    destructive = DarkDestructive,
)

/** 当前主题的颜色令牌集，由 AppTheme 提供；默认浅色。 */
val LocalAppColors = staticCompositionLocalOf { LightAppColors }

// ---- 主题令牌：@Composable getter，读取当前 LocalAppColors ----

val AppWarmBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.warmBg

val AppCardBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.cardBg

val AppSubtleBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.subtleBg

val AppDisabledBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.disabledBg

val AppFg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fg

val AppFgSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgSecondary

val AppFgMuted: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.fgMuted

val AppAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accent

val AppAccentStrong: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentStrong

val AppNeedAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.needAccent

val AppNeedSubtleBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.needSubtleBg

val AppWantAccent: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.wantAccent

val AppWantSubtleBg: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.wantSubtleBg

val AppBorder: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.border

val AppBorderSubtle: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.borderSubtle

val AppStatusAttention: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.statusAttention

val AppStatusDot: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.statusDot

val AppDestructive: Color
    @Composable @ReadOnlyComposable get() = LocalAppColors.current.destructive
