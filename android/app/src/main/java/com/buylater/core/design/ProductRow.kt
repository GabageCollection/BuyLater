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
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.core.util.formatPrice
import com.buylater.core.util.formatShortDate
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import com.buylater.domain.model.categoryName
import com.buylater.core.util.formatDate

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
    // 商品概览页原型模式：简化状态文案、目标价提示、等宽日期
    prototypeStyle: Boolean = false,
    rowPadding: PaddingValues = PaddingValues(Dimens.CardPadding),
) {
    // 行高固定（标题/副文案均 maxLines=1），animateContentSize 几乎不触发却持续产生测量开销，故不使用
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .cardChrome()
                // 列表项密集，关闭触觉反馈避免连续震动
                .pressableClickable(onClick = onClick, haptic = false)
                .padding(rowPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 分类图标与详情页头部共享元素过渡（预览/无导航场景自动退化）
            Box(modifier = Modifier) {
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
                    text = buildProductMeta(
                        product = product,
                        includeStatus = showStatusChip,
                        prototypeStyle = prototypeStyle,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (prototypeStyle) AppFgSecondary else AppFgMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }


        }

        if (showDivider) {
            Spacer(modifier = Modifier.height(Dimens.ProductListItemSpacing))
        }
    }
}

private fun buildProductMeta(
    product: Product,
    includeStatus: Boolean,
    prototypeStyle: Boolean,
): String {
    val parts = mutableListOf<String>()
    if (includeStatus) {
        parts.add(if (prototypeStyle) product.status.simpleDisplayName else product.status.displayName)
    }
    product.plannedPrice?.let { parts.add("计划 ${formatPrice(it)}") }
    if (product.categoryId != ProductCategory.OTHER.id) parts.add(product.categoryName())
    when (product.status) {
        ProductStatus.COOLING -> product.coolingEndAt?.let { parts.add("回顾 ${formatDate(it)}") }
        ProductStatus.WAITING_DATE -> product.reminderDate?.let { parts.add("回顾 ${formatDate(it)}") }
        ProductStatus.WAITING_FESTIVAL -> product.festivalDate?.let { parts.add("购物节 ${com.buylater.core.util.formatFestivalDate(it)}") }
        else -> Unit
    }
    if (parts.isEmpty()) parts.add("尚未设置决策条件")
    return parts.joinToString(" · ")
}

@Composable
private fun StatusDotWithIcon(status: ProductStatus, categoryId: String, showDot: Boolean) {
    val dotColor = when (status) {
        ProductStatus.REVIEW_DUE, ProductStatus.READY_TO_BUY -> AppStatusAttention
        else -> AppStatusDot
    }

    Box(
        modifier = Modifier.size(Dimens.ProductTileSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.ProductTileSize)
                .background(AppSubtleBg, RoundedCornerShape(IconTileCorner)),
            contentAlignment = Alignment.Center,
        ) {
            ProductCategoryIcon(categoryId = categoryId)
        }
        if (showDot && (status == ProductStatus.REVIEW_DUE || status == ProductStatus.READY_TO_BUY)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(Dimens.StatusDotSize)
                    .background(dotColor, CircleShape),
            )
        }
    }
}
