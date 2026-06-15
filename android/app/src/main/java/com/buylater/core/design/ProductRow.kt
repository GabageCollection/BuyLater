package com.buylater.core.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.Product

@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 类型图标 - 浅灰圆角背景
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(
                    Color(0xFFF5F6FA),
                    RoundedCornerShape(12.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(product.category.emoji, fontSize = 22.sp)
        }

        // 信息区
        Column(modifier = Modifier.weight(1f)) {
            // 第一行：商品名称
            Text(
                text = product.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1C1C1E),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            // 第二行：状态名 · 类型名 · 价格信息
            Row {
                Text(
                    text = product.status.displayName,
                    color = Color(product.status.color),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = " · ",
                    color = Color(0xFF8E8E93),
                    fontSize = 12.sp,
                )
                Text(
                    text = "${product.category.emoji} ${product.category.displayName}",
                    color = Color(0xFF8E8E93),
                    fontSize = 12.sp,
                )
                Text(
                    text = " · ",
                    color = Color(0xFF8E8E93),
                    fontSize = 12.sp,
                )
                Text(
                    text = buildPriceText(product),
                    color = Color(0xFF8E8E93),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun buildPriceText(product: Product): String {
    return when {
        product.currentPrice != null -> {
            val current = formatPrice(product.currentPrice)
            if (product.targetPrice != null) {
                "$current → ${formatPrice(product.targetPrice)}"
            } else {
                current
            }
        }
        product.targetPrice != null -> "→ ${formatPrice(product.targetPrice)}"
        else -> "目标价未设置"
    }
}
