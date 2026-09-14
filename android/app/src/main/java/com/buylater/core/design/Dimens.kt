package com.buylater.core.design

import androidx.compose.ui.unit.dp

/** 布局尺寸令牌 */
object Dimens {
    /**
     * 悬浮导航栏（dock）完全悬浮于内容之上时，列表底部需要的留白：
     * 栏高 64dp + 底部浮起 14dp + 系统导航 inset 上限 + 余量。
     * 顶层页面的滚动内容以此作为底部 padding，保证最后一项能完整滚出 dock 遮挡区。
     */
    val BottomDockClearance = 140.dp
}
