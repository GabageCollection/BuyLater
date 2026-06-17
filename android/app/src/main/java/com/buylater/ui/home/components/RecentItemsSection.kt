package com.buylater.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.Product

@Composable
fun RecentItemsSection(
    products: List<Product>,
    onProductClick: (String) -> Unit,
    onViewAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // 标题行
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "最近添加",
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

        if (products.isEmpty()) {
            // 空状态使用浅灰卡片背景
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFFFFFFF))
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📭", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "还没有添加商品，点击右下角 + 开始记录吧",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            // 无 Card 包裹，border-bottom 风格
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFFFFFFF)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    products.forEachIndexed { index, product ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = { onProductClick(product.id) })
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // 图标
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF5F6FA)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(com.buylater.core.util.getCategoryEmoji(product.categoryId), fontSize = 18.sp)
                            }
                            // 信息
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color(0xFF1C1C1E),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = buildPriceText(product),
                                    fontSize = 12.sp,
                                    color = Color(0xFF86868B),
                                    maxLines = 1,
                                )
                            }
                            // 状态标签
                            Text(
                                text = product.status.displayName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(product.status.color),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(product.status.color).copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (index < products.lastIndex) {
                            HorizontalDivider(
                                color = Color(0xFFF0F0F0),
                                modifier = Modifier.padding(start = 50.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildPriceText(product: Product): String {
    return when {
        product.currentPrice != null -> {
            val current = "¥${String.format("%.0f", product.currentPrice)}"
            if (product.targetPrice != null) {
                "$current → ¥${String.format("%.0f", product.targetPrice)}"
            } else {
                current
            }
        }
        product.targetPrice != null -> "→ ¥${String.format("%.0f", product.targetPrice)}"
        else -> ""
    }
}
