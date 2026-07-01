package com.buylater.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.StatusChip
import com.buylater.core.design.animation.pressableScale
import com.buylater.core.theme.BuyLaterAccent
import com.buylater.core.theme.BuyLaterCard
import com.buylater.core.theme.BuyLaterFg
import com.buylater.core.theme.BuyLaterMuted
import com.buylater.core.theme.BuyLaterSuccess
import com.buylater.core.theme.StatusAbandoned
import com.buylater.core.theme.StatusCooling
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.ProductStatus
import com.buylater.ui.home.TodayFocusItem

@Composable
fun TodayFocusSection(
    items: List<TodayFocusItem>,
    onProductClick: (String) -> Unit,
    onQuickDecision: (String, ProductStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    Column(modifier = modifier) {
        // 标题
        Text(
            "今日关注",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        // 关注项列表
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { item ->
                TodayFocusCard(
                    item = item,
                    onClick = { onProductClick(item.product.id) },
                    onQuickDecision = { status -> onQuickDecision(item.product.id, status) },
                )
            }
        }
    }
}

@Composable
private fun TodayFocusCard(
    item: TodayFocusItem,
    onClick: () -> Unit,
    onQuickDecision: (ProductStatus) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BuyLaterCard)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 原因图标
            Text(
                text = item.reason.emoji,
                fontSize = 24.sp,
                modifier = Modifier.size(32.dp),
            )

            // 商品信息
            Column(modifier = Modifier.weight(1f)) {
                // 商品名称
                Text(
                    text = item.product.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = BuyLaterFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                // 原因标签 + 详情
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.reason.label,
                        fontSize = 12.sp,
                        color = BuyLaterAccent,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = item.detail,
                        fontSize = 12.sp,
                        color = BuyLaterMuted,
                    )
                }
            }

            // 价格信息
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (item.product.currentPrice != null) {
                    Text(
                        text = formatPrice(item.product.currentPrice),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = BuyLaterFg,
                    )
                }

                // 目标价状态
                if (item.product.targetPrice != null && item.product.currentPrice != null) {
                    if (item.product.isPriceReached) {
                        Text(
                            text = "✓ 已达目标价",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = BuyLaterSuccess,
                        )
                    } else {
                        val gap = item.product.targetPrice - item.product.currentPrice
                        Text(
                            text = "差 ¥${String.format("%.0f", gap)}",
                            fontSize = 11.sp,
                            color = BuyLaterMuted,
                        )
                    }
                }
            }
        }

        // 快速决策按钮（仅对需要决策的商品显示）
        if (item.product.status != ProductStatus.PURCHASED && item.product.status != ProductStatus.ABANDONED) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 已购买
                DecisionButton(
                    text = "已购买",
                    color = BuyLaterSuccess,
                    onClick = { onQuickDecision(ProductStatus.PURCHASED) },
                    modifier = Modifier.weight(1f),
                )
                // 已放弃
                DecisionButton(
                    text = "已放弃",
                    color = StatusAbandoned,
                    onClick = { onQuickDecision(ProductStatus.ABANDONED) },
                    modifier = Modifier.weight(1f),
                )
                // 再冷静7天
                DecisionButton(
                    text = "再冷静",
                    color = StatusCooling,
                    onClick = { onQuickDecision(ProductStatus.COOLING) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DecisionButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
            .pressableScale(onClick = onClick)
            .padding(vertical = 6.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}
