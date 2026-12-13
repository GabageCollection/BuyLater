package com.buylater.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// ---- BuyLater 瑞士工具风圆角令牌（收紧圆角，增强利落感）----
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** 商品/分组卡片统一圆角 */
val CardCorner = 16.dp

/** 底部弹窗顶部圆角 */
val SheetCorner = 24.dp

/** 胶囊按钮/输入框圆角 */
val PillCorner = 18.dp

/** 小型 pill/Tab/分段按钮圆角 */
val SmallPillCorner = 12.dp

/** 搜索栏圆角 */
val SearchBarCorner = 12.dp

/** 图标底色块圆角 */
val IconTileCorner = 10.dp

/** 底部导航栏圆角 */
val DockCorner = 24.dp

/** 全圆胶囊（50% 圆角） */
val CapsuleShape = RoundedCornerShape(percent = 50)
