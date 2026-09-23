package com.buylater.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.core.util.formatPrice
import com.buylater.core.util.formatShortDate
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus

private val CardSpacing = 12.dp

/**
 * 轻量商品卡片：暖白背景、1px 暖灰边框、20dp 圆角、标题突出、副文案合并为一行弱文字。
 */
@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    // 分区标题已表达状态的场景（如"本周需决策"）传 false，隐藏行内状态呈现
    showStatusChip: Boolean = true,
) {
    // 行高固定（标题/副文案均 maxLines=1），animateContentSize 几乎不触发却持续产生测量开销，故不使用
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cardChrome()
                // 列表项密集，关闭触觉反馈避免连续震动
                .pressableClickable(onClick = onClick, haptic = false)
                .padding(Dimens.CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 分类图标与详情页头部共享元素过渡（预览/无导航场景自动退化）
            Box(modifier = Modifier.sharedProductIcon(product.id)) {
                StatusDotWithIcon(product.status, product.categoryId, showDot = showStatusChip)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = AppFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = buildProductMeta(product, includeStatus = showStatusChip),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppFgMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val dateStr = formatShortDate(product.createdAt)
            if (dateStr != null) {
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    color = AppFgMuted,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }

        if (showDivider) {
            Spacer(modifier = Modifier.height(CardSpacing))
        }
    }
}

private fun buildProductMeta(product: Product, includeStatus: Boolean): String {
    val parts = mutableListOf<String>()
    if (includeStatus) {
        parts.add(product.status.displayName)
    }
    product.currentPrice?.let { parts.add(formatPrice(it)) }
    ProductCategory.fromId(product.categoryId).takeIf { it != ProductCategory.OTHER }?.let {
        parts.add(it.displayName)
    }
    return parts.joinToString(" · ")
}

@Composable
private fun StatusDotWithIcon(status: ProductStatus, categoryId: String, showDot: Boolean) {
    val dotColor = when (status) {
        ProductStatus.REVIEW_DUE, ProductStatus.READY_TO_BUY -> AppStatusAttention
        else -> AppStatusDot
    }

    Box(
        modifier = Modifier.size(46.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(AppSubtleBg, RoundedCornerShape(IconTileCorner)),
            contentAlignment = Alignment.Center,
        ) {
            Text(ProductCategory.fromId(categoryId).emoji, fontSize = 22.sp)
        }
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(7.dp)
                    .background(dotColor, CircleShape),
            )
        }
    }
}
