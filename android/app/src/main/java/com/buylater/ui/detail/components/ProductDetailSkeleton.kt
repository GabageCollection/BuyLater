package com.buylater.ui.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.design.Placeholder
import com.buylater.core.theme.CardCorner
import com.buylater.core.theme.IconTileCorner
import com.buylater.core.theme.SmallPillCorner

@Composable
fun ProductDetailSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 顶部信息：图标 + 标题/状态行（与详情页头部结构一致）
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Placeholder(
                modifier = Modifier.size(52.dp),
                shape = RoundedCornerShape(IconTileCorner),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Placeholder(modifier = Modifier.size(width = 180.dp, height = 22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Placeholder(
                        modifier = Modifier.size(width = 60.dp, height = 20.dp),
                        shape = RoundedCornerShape(SmallPillCorner),
                    )
                    Placeholder(modifier = Modifier.size(width = 100.dp, height = 20.dp))
                }
            }
        }
        // 内容卡片
        repeat(3) {
            Placeholder(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                shape = RoundedCornerShape(CardCorner),
            )
        }
    }
}
