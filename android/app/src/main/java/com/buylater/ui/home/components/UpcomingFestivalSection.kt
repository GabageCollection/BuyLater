package com.buylater.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.util.formatPrice
import com.buylater.ui.home.FestivalSummary

@Composable
fun UpcomingFestivalSection(
    festivals: List<FestivalSummary>,
    onFestivalClick: () -> Unit,
    onViewAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "即将到来的购物节",
                style = MaterialTheme.typography.headlineMedium,
            )
            if (onViewAll != null) {
                Text(
                    "查看全部 →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable(onClick = onViewAll),
                )
            }
        }
        festivals.forEach { summary ->
            val daysText = if (summary.daysUntil == 0) "今天" else "还有 ${summary.daysUntil} 天"
            val faded = summary.hasEnded
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onFestivalClick)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(summary.festival.emoji, fontSize = 24.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        summary.festival.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${summary.productCount} 件商品 · ${formatPrice(summary.targetTotal)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    daysText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (faded) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .background(
                            if (faded) MaterialTheme.colorScheme.surface
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            MaterialTheme.shapes.extraLarge,
                        )
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
        }
    }
}
