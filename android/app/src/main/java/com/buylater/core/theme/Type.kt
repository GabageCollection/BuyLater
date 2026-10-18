package com.buylater.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ---- BuyLater 自然主义设计系统字体 ----
//
// 字族映射（对齐 opendesign 原型的 --font-display / --font-body / --font-mono）：
//   标题（display*/headline*）→ 衬线；正文/标签（title*/body*/label*）→ 无衬线；数字 → 等宽 + tnum。

/**
 * 标题字族：衬线。
 * Android 无内置衬线中文字体，FontFamily.Serif 落到系统 serif 字体：
 * 拉丁字母与数字呈衬线；中文 glyph 在多数 ROM 上会再回退到系统默认黑体，
 * 即"标题衬线"目前只对拉丁字符生效。要完整还原原型的宋体中文标题，
 * 需内置 Noto Serif SC 等字体资产——按约定暂不引入字体依赖/资产，待确认后再补。
 */
val AppDisplayFontFamily: FontFamily = FontFamily.Serif

/** 正文字族：无衬线（系统默认，等价于原型的 PingFang SC / system-ui 栈）。 */
val AppBodyFontFamily: FontFamily = FontFamily.Default

/** 数字字族：等宽。价格/日期/倒计时/计数专用，配合 [withTabularNumbers] 的 tnum 使用。 */
val AppMonoFontFamily: FontFamily = FontFamily.Monospace

val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = AppDisplayFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        letterSpacing = (-0.5).sp,
        lineHeight = 36.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = AppDisplayFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        letterSpacing = (-0.4).sp,
        lineHeight = 32.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = AppDisplayFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
        lineHeight = 30.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = AppDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        letterSpacing = (-0.3).sp,
        lineHeight = 30.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = AppDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = (-0.3).sp,
        lineHeight = 28.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = AppDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 17.sp,
        lineHeight = 28.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = AppBodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.2.sp,
        lineHeight = 14.sp,
    ),
)

    /** 页面标题：22sp 衬线常规字重，统一顶层页面标题语义。 */
val AppPageTitle = AppTypography.displaySmall

/** 详情标题：沿用页面标题规格，使用半粗字重突出实体名称。 */
val AppDetailTitle = AppPageTitle.copy(fontWeight = FontWeight.SemiBold)

/** 分区标题：21sp、30sp 行高，保留 headlineSmall 的衬线中等字重风格。 */
val AppSectionHeader = AppTypography.headlineSmall.copy(
    fontSize = 21.sp,
    lineHeight = 30.sp,
)

/** 空状态 emoji 图标视觉尺寸。 */
val AppEmptyStateIcon = 44.sp

/** 详情页正文较紧凑的两档语义行高。 */
val AppDetailBodyLineHeight = 22.sp
val AppDetailHintLineHeight = 20.sp


private const val TabularFigures = "tnum"

/** 切到等宽字族并开启表格数字（tabular figures）：数字等宽对齐，避免刷新时宽度跳动。 */
fun TextStyle.withTabularNumbers(): TextStyle =
    copy(fontFamily = AppMonoFontFamily, fontFeatureSettings = TabularFigures)

/** 小数字：筛选徽标计数等（11sp）。 */
val AppNumBadge = AppTypography.labelSmall.withTabularNumbers()

/** 计数/日期：分区计数、商品行日期、eyebrow 统计行等（12sp）。 */
val AppNumLabel = AppTypography.labelMedium.withTabularNumbers()

/** 数值行：详情页价格/日期等标签-值行的值（14sp）。 */
val AppNumValue = AppTypography.labelLarge.withTabularNumbers()

/** 展示级大数字：购物节倒计时等（衬线 60sp，对齐原型首页倒计时）。 */
val AppDisplayHero = TextStyle(
    fontFamily = AppDisplayFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 60.sp,
    letterSpacing = (-1).sp,
    lineHeight = 64.sp,
)

