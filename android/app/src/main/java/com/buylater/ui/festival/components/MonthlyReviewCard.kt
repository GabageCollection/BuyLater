package com.buylater.ui.festival.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buylater.core.theme.AppBorder
import com.buylater.core.theme.AppCardBg
import com.buylater.core.theme.AppFg
import com.buylater.core.theme.AppFgMuted
import com.buylater.core.theme.CardCorner
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.MonthlyDecisionReview

@Composable
fun MonthlyReviewCard(review: MonthlyDecisionReview, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AppCardBg, RoundedCornerShape(CardCorner))
            .border(1.dp, AppBorder, RoundedCornerShape(CardCorner))
            .padding(18.dp),
    ) {
        Text("本月决策报告", style = MaterialTheme.typography.titleMedium, color = AppFg)
        Spacer(Modifier.height(4.dp))
        Text(
            "数据仅保存在本机，帮助你看见自己的购买节奏。",
            style = MaterialTheme.typography.bodySmall,
            color = AppFgMuted,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            ReviewValue("记录", "${review.recordedCount} 件", Modifier.weight(1f))
            ReviewValue("已决策", "${review.decidedCount} 件", Modifier.weight(1f))
            ReviewValue("冷静后放弃", "${review.coolingAbandonedCount} 件", Modifier.weight(1f))
        }
        if (review.abandonedCount > 0) {
            Spacer(Modifier.height(12.dp))
            Text(
                "本月避免支出估算 ¥${formatPrice(review.avoidedSpendingEstimate)} · " +
                    "${review.coolingEffectRate}% 的放弃商品经历过冷静期",
                style = MaterialTheme.typography.bodySmall,
                color = AppFgMuted,
            )
        }
    }
}

@Composable
private fun ReviewValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = AppFg)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = AppFgMuted)
    }
}
