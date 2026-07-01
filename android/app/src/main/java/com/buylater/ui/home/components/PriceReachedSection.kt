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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.theme.BuyLaterCard
import com.buylater.core.theme.BuyLaterFg
import com.buylater.core.theme.BuyLaterGreen
import com.buylater.core.theme.BuyLaterMuted
import com.buylater.core.util.formatPrice
import com.buylater.domain.model.Product

@Composable
fun PriceReachedSection(
    products: List<Product>,
    onProductClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (products.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "🎯 已达到目标价",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "${products.size}件",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            products.forEach { product ->
                PriceReachedCard(
                    product = product,
                    onClick = { onProductClick(product.id) },
                )
            }
        }
    }
}

@Composable
private fun PriceReachedCard(
    product: Product,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BuyLaterCard)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 图标
        Text(
            text = "🎯",
            fontSize = 24.sp,
            modifier = Modifier.size(32.dp),
        )

        // 商品信息
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = BuyLaterFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (product.currentPrice != null) {
                    Text(
                        text = "现价 ${formatPrice(product.currentPrice)}",
                        fontSize = 12.sp,
                        color = BuyLaterGreen,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (product.targetPrice != null) {
                    Text(
                        text = "目标 ${formatPrice(product.targetPrice)}",
                        fontSize = 12.sp,
                        color = BuyLaterMuted,
                    )
                }
            }
        }

        // 行动提示
        Text(
            text = "可购买",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = BuyLaterGreen,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(BuyLaterGreen.copy(alpha = 0.1f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
