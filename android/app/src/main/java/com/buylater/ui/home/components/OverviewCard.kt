package com.buylater.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.animation.AnimatedCount
import com.buylater.core.theme.BuyLaterAccent
import com.buylater.core.theme.BuyLaterCard
import com.buylater.core.theme.BuyLaterDestructive
import com.buylater.core.theme.BuyLaterGreen
import com.buylater.core.theme.BuyLaterMuted
import com.buylater.ui.home.OverviewStats

@Composable
fun OverviewCard(
    stats: OverviewStats,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BuyLaterCard)
            .padding(16.dp),
    ) {
        Text(
            text = "决策概览",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OverviewItem(
                label = "想买",
                value = stats.wantCount,
                color = BuyLaterAccent,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            OverviewItem(
                label = "必买",
                value = stats.mustBuyCount,
                color = BuyLaterDestructive,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            OverviewItem(
                label = "冷静中",
                value = stats.coolingCount,
                color = BuyLaterMuted,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            OverviewItem(
                label = "达目标价",
                value = stats.priceReachedCount,
                color = BuyLaterGreen,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun OverviewItem(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedCount(
            count = value,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = color,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = BuyLaterMuted,
        )
    }
}
