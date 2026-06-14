package com.buylater.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.EmptyState
import com.buylater.core.design.ProductRow
import com.buylater.domain.model.Product

@Composable
fun RecentItemsSection(
    products: List<Product>,
    onProductClick: (String) -> Unit,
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
            EmptyState(icon = "📭", message = "还没有添加商品", modifier = Modifier)
        } else {
            products.forEach { product ->
                ProductRow(product = product, onClick = { onProductClick(product.id) })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
