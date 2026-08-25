package com.buylater.ui.festival.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.CardCorner
import com.buylater.core.util.formatPrice
import com.buylater.ui.festival.ReviewStats

@Composable
fun ReviewStatsCard(stats: ReviewStats, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppCardBg, RoundedCornerShape(CardCorner))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
            .padding(18.dp),
    ) {
        ReviewStatItem("已购", stats.purchasedCount.toString(), "冲动购买 ${stats.purchasedCount} 件", Modifier.weight(1f))
        ReviewStatItem("放弃", stats.abandonedCount.toString(), "避免支出估算 ¥${formatPrice(stats.abandonedTotalSaved)}", Modifier.weight(1f))
        ReviewStatItem("达目标价", stats.priceReachedCount.toString(), "推荐关注", Modifier.weight(1f))
    }
}
