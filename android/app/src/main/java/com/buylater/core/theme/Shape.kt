package com.buylater.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// ---- BuyLater 自然主义设计系统圆角 ----
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** 商品/分组卡片的统一圆角 */
val CardCorner = 20.dp

/** 底部弹窗顶部圆角 */
val SheetCorner = 28.dp

/** 胶囊按钮/输入框圆角 */
val PillCorner = 22.dp

/** 小型 pill/Tab 圆角 */
val SmallPillCorner = 14.dp

/** 搜索栏圆角 */
val SearchBarCorner = 16.dp

/** 图标底色块（商品行/购物节图标等）的圆角 */
val IconTileCorner = 14.dp

/** 底部导航 dock 圆角 */
val DockCorner = 32.dp

/**
 * 全圆胶囊（原型 pill/chip/toast 的 999px）：50% 圆角，两端为半圆。
 * 与 [PillCorner]/[SmallPillCorner] 的圆角矩形不同，这是"真胶囊"语义。
 */
val CapsuleShape = RoundedCornerShape(percent = 50)

