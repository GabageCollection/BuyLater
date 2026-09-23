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

    /** 卡片内边距标准，配合 Modifier.cardChrome() 使用 */
    val CardPadding = 16.dp
}
