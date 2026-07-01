package com.buylater.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.buylater.core.theme.BuyLaterSurface
import com.buylater.domain.model.ProductStatus

// 自定义排序：第一行 想买、冷静中、待决策，第二行 已购买、已放弃
private val orderedStatuses = listOf(
    ProductStatus.WANT,
    ProductStatus.COOLING,
    ProductStatus.PENDING_DECISION,
    ProductStatus.PURCHASED,
    ProductStatus.ABANDONED,
)

@Composable
fun StatusSummaryGrid(
    statusCounts: Map<ProductStatus, Int>,
    totalCount: Int,
    onStatusClick: (ProductStatus) -> Unit,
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
                "我的购物计划",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                "共 $totalCount 件",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // 4 列网格，分两行按自定义顺序展示
        orderedStatuses.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { status ->
                    val count = statusCounts[status] ?: 0
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onStatusClick(status) }
                            .background(BuyLaterSurface, RoundedCornerShape(12.dp))
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AnimatedCount(
                            count = count,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(status.color).copy(alpha = 0.85f),
                            ),
                        )
                        Text(
                            status.displayName,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
