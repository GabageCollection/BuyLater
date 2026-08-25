package com.buylater.core.design

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buylater.core.design.animation.pressableClickable
import com.buylater.core.theme.*
import com.buylater.core.util.formatPrice
import com.buylater.core.util.getCategoryEmoji
import com.buylater.domain.model.Product
import com.buylater.domain.model.ProductCategory
import com.buylater.domain.model.ProductStatus
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val ListDateFormatter = DateTimeFormatter.ofPattern("M/d")

/** 卡片统一圆角与间距常量 */
private val CardCornerRadius = CardCorner
private val CardSpacing = 12.dp
private val CardPadding = 16.dp

/**
 * 轻量商品卡片：暖白背景、1px 暖灰边框、20dp 圆角、标题突出、副文案合并为一行弱文字。
 */
@Composable
fun ProductRow(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
) {
    Column(
        modifier = modifier.animateContentSize(
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = com.buylater.core.design.animation.AnimationTokens.DurationSlow,
                easing = com.buylater.core.design.animation.AnimationTokens.EaseOut,
            ),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(CardCornerRadius))
                .border(1.dp, AppBorder, RoundedCornerShape(CardCornerRadius))
                .background(AppCardBg)
                .pressableClickable(onClick = onClick)
                .semantics { role = Role.Button }
                .padding(CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 分类图标与详情页头部共享元素过渡（预览/无导航场景自动退化）
            Box(modifier = Modifier.sharedProductIcon(product.id)) {
                StatusDotWithIcon(product.status, product.categoryId)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = buildProductMeta(product),
                    fontSize = 13.sp,
                    color = AppFgMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val dateStr = formatListDate(product.createdAt)
            if (dateStr != null) {
                Text(
                    text = dateStr,
                    fontSize = 12.sp,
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

private fun buildProductMeta(product: Product): String {
    val parts = mutableListOf<String>()
    parts.add(product.status.displayName)
    product.currentPrice?.let { parts.add("¥${formatPrice(it)}") }
    ProductCategory.fromId(product.categoryId).takeIf { it != ProductCategory.OTHER }?.let {
        parts.add(it.displayName)
    }
    return parts.joinToString(" · ")
}

@Composable
private fun StatusDotWithIcon(status: ProductStatus, categoryId: String) {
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
                .background(AppSubtleBg, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(getCategoryEmoji(categoryId), fontSize = 22.sp)
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 2.dp, end = 2.dp)
                .size(7.dp)
                .background(dotColor, RoundedCornerShape(50)),
        )
    }
}

private fun formatListDate(instant: java.time.Instant?): String? {
    if (instant == null) return null
    return instant.atZone(ZoneId.systemDefault())
        .toLocalDateTime()
        .format(ListDateFormatter)
}
