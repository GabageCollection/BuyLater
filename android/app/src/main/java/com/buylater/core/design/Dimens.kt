package com.buylater.core.design

import androidx.compose.ui.unit.dp

/** 布局尺寸令牌 */
object Dimens {
    /** 底部导航栏高 */
    val DockHeight = 60.dp

    /** 底部导航栏浮起距离 */
    val DockBottomOffset = 10.dp

    /** 顶层页面滚动内容底部留白，保证最后一项完整滚出底栏与 FAB */
    val BottomDockClearance = 104.dp

    /** 顶部操作按钮（返回、设置、更多等图标按钮）的统一触控尺寸 */
    val TopActionSize = 44.dp

    /**
     * 最小触控区尺寸：色块等"视觉尺寸很小"的可点击目标，
     * 用它的容器撑到该尺寸，保证点得中（勿把视觉尺寸直接当作触控尺寸）。
     */
    val TouchTarget = 44.dp

    /** 卡片内边距标准，配合 Modifier.cardChrome() 使用 */
    val CardPadding = 16.dp

    /** 详情页信息卡内边距，对齐商品详情原型的 18dp 内容留白 */
    val DetailSectionCardPadding = 18.dp

    /** 详情页固定操作栏顶部与底部留白（底部另叠加系统导航 inset） */
    val DetailActionBarTopPadding = 12.dp
    val DetailActionBarBottomPadding = 16.dp

    /** 详情页滚动内容顶部与底部留白 */
    val DetailContentTopPadding = 6.dp
    val DetailContentBottomPadding = 24.dp

    /** 商品行的水平内边距 */
    val ProductRowHorizontalPadding = 14.dp

    /** 商品行的垂直内边距 */
    val ProductRowVerticalPadding = 12.dp

    /** 商品行之间的间距 */
    val ProductListItemSpacing = 10.dp

    /** dock 水平边距 */
    val DockHorizontalMargin = 20.dp

    /** 全局及清单详情页 FAB 直径 */
    val FabSize = 52.dp

    /** 商品行/清单行的图标瓦片尺寸 */
    val ProductTileSize = 40.dp

    /** 商品状态点直径（对齐原型 .sdot 7px） */
    val StatusDotSize = 7.dp

    /** 预算条高度（4dp 细线，轨道 AppBorder / 填充 AppFg） */
    val BudgetBarHeight = 4.dp
}
