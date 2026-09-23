package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppShapes
import com.buylater.core.theme.CardCorner

/**
 * 列表骨架屏：卡片式行占位，用于首页/清单页冷启动加载，避免白屏。
 *
 * 色块统一复用 [Placeholder] 的 shimmer（与详情页骨架同一风格，不再各用一套动画），
 * 其无限循环已随无障碍"移除动画"设置降级为静态底色。
 */
@Composable
fun SkeletonRows(
    count: Int = 4,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) { SkeletonRow() }
    }
}

@Composable
private fun SkeletonRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(CardCorner))
            .background(AppCardBg)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Placeholder(modifier = Modifier.size(36.dp), shape = CircleShape)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Placeholder(
                modifier = Modifier
                    .width(140.dp)
                    .height(14.dp),
                shape = AppShapes.extraSmall,
            )
            Placeholder(
                modifier = Modifier
                    .width(90.dp)
                    .height(11.dp),
                shape = AppShapes.extraSmall,
            )
        }
    }
}