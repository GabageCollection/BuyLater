package com.buylater.core.design

import androidx.compose.ui.unit.dp

/** 布局尺寸令牌 */
object Dimens {
    /** 悬浮导航栏（dock）栏高 */
    val DockHeight = 64.dp

    /** 悬浮导航栏（dock）底部浮起距离 */
    val DockBottomOffset = 14.dp

    /**
     * 悬浮导航栏（dock）完全悬浮于内容之上时，列表底部需要的留白：
     * [DockHeight] + [DockBottomOffset] + 系统导航 inset 上限 + 余量。
     * 顶层页面的滚动内容以此作为底部 padding，保证最后一项能完整滚出 dock 遮挡区。
     */
    val BottomDockClearance = 140.dp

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
    val ProductListItemSpacing = 12.dp

    /** dock 水平边距（悬浮胶囊距屏幕左右缘） */
    val DockHorizontalMargin = 20.dp

    /** 全局及清单详情页 FAB 直径（墨色正圆） */
    val FabSize = 44.dp

    /** 商品行/清单行的图标瓦片尺寸（对齐原型 .tile 46px；ListCard 的 44dp 色块属不同语义，见 ListsComponents） */
    val ProductTileSize = 46.dp

    /** 商品状态点直径（对齐原型 .sdot 7px） */
    val StatusDotSize = 7.dp

    /** 预算条高度（4dp 细线，轨道 AppBorder / 填充 AppFg） */
    val BudgetBarHeight = 4.dp
}
